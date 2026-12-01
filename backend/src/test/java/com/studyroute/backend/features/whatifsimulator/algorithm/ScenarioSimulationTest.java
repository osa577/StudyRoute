package com.studyroute.backend.features.whatifsimulator.algorithm;

import static com.studyroute.backend.features.whatifsimulator.algorithm.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import com.studyroute.backend.features.whatifsimulator.algorithm.ScenarioChanges.AvailabilityOverride;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScenarioChanges.DeadlineOverride;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleComparator.ComparisonInput;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleComparator.OriginalSession;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** End-to-end what-if flow on the pure algorithms: original plan -> scenario -> recalculation -> comparison. */
class ScenarioSimulationTest {
    private final SchedulingEngine engine = new SchedulingEngine();
    // Two evenings: day 0 18:00-20:00, day 1 18:00-20:00.
    private final List<AvailabilityPeriod> periods = List.of(
            new AvailabilityPeriod(DAY, 1080, 1200, true), new AvailabilityPeriod(DAY.plusDays(1), 1080, 1200, true));
    private final List<SchedulingActivity> activities = List.of(topic(1, 60), topic(2, 60, 1L));

    private ScheduleResult schedule(List<AvailabilityPeriod> p, List<SchedulingActivity> a, List<TimeWindow> blocked, Instant from) {
        var windows = AvailabilityProcessor.toWindows(p, UTC, from, at(2, "00:00"), blocked);
        var input = new SchedulingInput(windows, a, Set.of(), at(2, "00:00"), 15);
        var result = engine.generateSchedule(input);
        assertEquals(List.of(), ScheduleValidator.validate(result.sessions(), input));
        return result;
    }

    private static List<OriginalSession> asOriginal(ScheduleResult result) {
        List<OriginalSession> sessions = new ArrayList<>();
        long id = 100;
        for (PlannedSession s : result.sessions()) sessions.add(new OriginalSession(id++, s.activity(), s.start(), s.end()));
        return sessions;
    }

    private static Map<ActivityKey, SchedulingActivity> byKey(List<SchedulingActivity> list) {
        Map<ActivityKey, SchedulingActivity> map = new HashMap<>();
        for (SchedulingActivity a : list) map.put(a.key(), a);
        return map;
    }

    @Test void missedSessionIsRescheduledAndOriginalStateIsUntouched() {
        ScheduleResult original = schedule(periods, activities, List.of(), at("00:00"));
        assertEquals(at("18:00"), original.sessions().get(0).start());
        var originalSessions = asOriginal(original);
        OriginalSession missed = originalSessions.get(0);                     // topic 1, 18:00-19:00 on day 0

        var changes = new ScenarioChanges(List.of(missed.sessionId()), List.of(), List.of());
        var missedSlots = List.of(new TimeWindow(missed.start(), missed.end(), false));
        var periodsBefore = List.copyOf(periods);
        var activitiesBefore = List.copyOf(activities);
        var state = ScenarioProcessor.apply(periods, activities, changes, missedSlots);
        assertEquals(periodsBefore, periods);
        assertEquals(activitiesBefore, activities);

        ScheduleResult simulated = schedule(state.periods(), state.activities(), state.blockedWindows(), at("00:00"));
        // Topic 1 moves to 19:00; topic 2 must wait for it and moves to the next evening.
        assertEquals(new PlannedSession(ActivityKey.topic(1), at("19:00"), at("20:00")), simulated.sessions().get(0));
        assertEquals(new PlannedSession(ActivityKey.topic(2), at(1, "18:00"), at(1, "19:00")), simulated.sessions().get(1));

        var windows = AvailabilityProcessor.toWindows(state.periods(), UTC, at("00:00"), at(2, "00:00"), state.blockedWindows());
        var outcome = ScheduleComparator.compare(new ComparisonInput(originalSessions, simulated, byKey(activities),
                byKey(state.activities()), Set.of(missed.sessionId()), windows, at("00:00"), at(2, "00:00")));
        assertEquals(2, outcome.comparison().differences().rescheduledSessions());
        assertEquals(0, outcome.comparison().differences().addedSessions());
        assertEquals("Rescheduled due to missed session", outcome.proposals().get(0).changeReason());
        assertEquals(Long.valueOf(missed.sessionId()), outcome.proposals().get(0).sourceSessionId());
        assertEquals(120, outcome.comparison().simulated().scheduledMinutes());
        assertEquals(0, outcome.comparison().simulated().unscheduledActivities());
    }

    @Test void reducedAvailabilityLeavesWorkUnscheduled() {
        var changes = new ScenarioChanges(List.of(), List.of(
                new AvailabilityOverride(DAY, List.of(new AvailabilityPeriod(DAY, 1080, 1110, true))),
                new AvailabilityOverride(DAY.plusDays(1), List.of())), List.of());
        var state = ScenarioProcessor.apply(periods, activities, changes, List.of());
        ScheduleResult simulated = schedule(state.periods(), state.activities(), List.of(), at("00:00"));
        assertEquals(30, simulated.scheduledMinutes());
        assertEquals(2, simulated.unscheduledActivities().size());
        assertEquals("PREREQUISITE_BLOCKED", simulated.unscheduledActivities().get(1).reasonCode());
    }

    @Test void increasedAvailabilityIsUsed() {
        var changes = new ScenarioChanges(List.of(), List.of(
                new AvailabilityOverride(DAY, List.of(new AvailabilityPeriod(DAY, 600, 720, true)))), List.of());
        var state = ScenarioProcessor.apply(periods, List.of(topic(1, 240)), changes, List.of());
        ScheduleResult simulated = schedule(state.periods(), state.activities(), List.of(), at("00:00"));
        assertEquals(240, simulated.scheduledMinutes());
        assertEquals(at("10:00"), simulated.sessions().get(0).start());
    }

    @Test void deadlineChangeUsesHypotheticalDeadlineOnly() {
        var original = List.of(task(10, 120, 3, at(1, "20:00"), null));
        var changes = new ScenarioChanges(List.of(), List.of(), List.of(new DeadlineOverride(10, at("19:00"))));
        var state = ScenarioProcessor.apply(periods, original, changes, List.of());
        assertEquals(at(1, "20:00"), original.get(0).deadline());
        assertEquals(at("19:00"), state.activities().get(0).deadline());

        ScheduleResult before = schedule(periods, original, List.of(), at("00:00"));
        ScheduleResult after = schedule(state.periods(), state.activities(), List.of(), at("00:00"));
        assertTrue(before.unscheduledActivities().isEmpty());
        assertEquals(60, after.scheduledMinutes());
        assertEquals("DEADLINE_CONFLICT", after.unscheduledActivities().get(0).reasonCode());

        var outcome = ScheduleComparator.compare(new ComparisonInput(asOriginal(before), after, byKey(original),
                byKey(state.activities()), Set.of(), AvailabilityProcessor.toWindows(periods, UTC, at("00:00"), at(2, "00:00"), List.of()),
                at("00:00"), at(2, "00:00")));
        assertEquals(0, outcome.comparison().original().deadlineConflicts());
        assertEquals(1, outcome.comparison().simulated().deadlineConflicts());
        assertEquals(1, outcome.comparison().differences().rescheduledSessions());
        assertEquals("Moved due to deadline change", outcome.proposals().get(0).changeReason());
        assertFalse(outcome.comparison().warnings().isEmpty());
    }

    @Test void identicalPlanIsReportedUnchanged() {
        ScheduleResult original = schedule(periods, activities, List.of(), at("00:00"));
        var outcome = ScheduleComparator.compare(new ComparisonInput(asOriginal(original), original, byKey(activities),
                byKey(activities), Set.of(), AvailabilityProcessor.toWindows(periods, UTC, at("00:00"), at(2, "00:00"), List.of()),
                at("00:00"), at(2, "00:00")));
        assertEquals(2, outcome.comparison().differences().unchangedSessions());
        assertTrue(outcome.comparison().changes().isEmpty());
        Set<String> types = new HashSet<>();
        outcome.proposals().forEach(p -> types.add(p.changeType()));
        assertEquals(Set.of("UNCHANGED"), types);
    }
}
