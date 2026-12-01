package com.studyroute.backend.features.whatifsimulator.algorithm;

import static com.studyroute.backend.features.whatifsimulator.algorithm.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SchedulingEngineTest {
    private final SchedulingEngine engine = new SchedulingEngine();

    private ScheduleResult run(List<TimeWindow> windows, List<SchedulingActivity> activities, Set<Long> satisfied) {
        SchedulingInput input = input(windows, activities, satisfied);
        ScheduleResult result = engine.generateSchedule(input);
        assertEquals(List.of(), ScheduleValidator.validate(result.sessions(), input), "hard constraints");
        return result;
    }

    @Test void prerequisiteIsScheduledBeforeDependent() {
        var result = run(List.of(window("18:00", "21:00", true)),
                List.of(topic(2, 60, 1L), topic(1, 60)), Set.of());
        assertEquals(List.of(
                new PlannedSession(ActivityKey.topic(1), at("18:00"), at("19:00")),
                new PlannedSession(ActivityKey.topic(2), at("19:00"), at("20:00"))), result.sessions());
        assertTrue(result.unscheduledActivities().isEmpty());
    }

    @Test void urgentTaskStillWaitsForItsFoundationTopic() {
        // Task 10 (critical, due tomorrow) practises topic 2, which needs topic 1 first.
        var result = run(List.of(window("18:00", "22:00", true)),
                List.of(task(10, 60, 1, at(1, "12:00"), 2L, 1L), topic(1, 60), topic(2, 60, 1L)), Set.of());
        assertEquals(ActivityKey.topic(1), result.sessions().get(0).activity());
        assertEquals(ActivityKey.task(10), result.sessions().get(1).activity());
        assertEquals(at("19:00"), result.sessions().get(1).start());
    }

    @Test void completedPrerequisiteDoesNotBlock() {
        var result = run(List.of(window("18:00", "19:00", true)), List.of(topic(2, 60, 1L)), Set.of(1L));
        assertEquals(1, result.sessions().size());
    }

    @Test void sessionsNeverCrossTheDeadline() {
        var result = run(List.of(window("18:00", "20:00", true)),
                List.of(task(10, 120, 2, at("19:00"), null)), Set.of());
        assertEquals(List.of(new PlannedSession(ActivityKey.task(10), at("18:00"), at("19:00"))), result.sessions());
        assertEquals("DEADLINE_CONFLICT", result.unscheduledActivities().get(0).reasonCode());
        assertEquals(60, result.unscheduledActivities().get(0).remainingMinutes());
        assertEquals("DEADLINE_RISK", result.warnings().get(0).code());
    }

    @Test void longWorkIsSplitAcrossWindowsAndLeftoverIsReported() {
        var result = run(List.of(window("08:00", "09:00", true), window("18:00", "19:30", true)),
                List.of(topic(1, 180)), Set.of());
        assertEquals(2, result.sessions().size());
        assertEquals(150, result.scheduledMinutes());
        var unscheduled = result.unscheduledActivities().get(0);
        assertEquals("INSUFFICIENT_AVAILABILITY", unscheduled.reasonCode());
        assertEquals(30, unscheduled.remainingMinutes());
        assertEquals(150, unscheduled.scheduledMinutes());
    }

    @Test void prerequisiteOutsideThePlanBlocksTheDependent() {
        var result = run(List.of(window("18:00", "20:00", true)), List.of(topic(2, 60, 99L)), Set.of());
        assertTrue(result.sessions().isEmpty());
        assertEquals("PREREQUISITE_BLOCKED", result.unscheduledActivities().get(0).reasonCode());
    }

    @Test void preferredTimeIsUsedWhenItIsEnough() {
        var windows = List.of(window("08:00", "09:00", false), window("18:00", "20:00", true));
        var small = run(windows, List.of(topic(1, 60)), Set.of());
        assertEquals(at("18:00"), small.sessions().get(0).start());
        var large = run(windows, List.of(topic(1, 150)), Set.of());
        assertEquals(at("08:00"), large.sessions().get(0).start());
        assertEquals(150, large.scheduledMinutes());
    }

    @Test void deadlineWorkMayUseNonPreferredTime() {
        var result = run(List.of(window("08:00", "09:00", false), window("18:00", "20:00", true)),
                List.of(task(10, 60, 3, at(1, "09:00"), null)), Set.of());
        assertEquals(at("08:00"), result.sessions().get(0).start());
    }

    @Test void higherPriorityTaskGoesFirst() {
        var result = run(List.of(window("18:00", "20:00", true)),
                List.of(task(10, 60, 4, null, null), task(11, 60, 1, null, null)), Set.of());
        assertEquals(ActivityKey.task(11), result.sessions().get(0).activity());
    }

    @Test void tooShortGapIsSkipped() {
        var result = run(List.of(window("18:00", "18:10", true), window("19:00", "20:00", true)),
                List.of(topic(1, 60)), Set.of());
        assertEquals(List.of(new PlannedSession(ActivityKey.topic(1), at("19:00"), at("20:00"))), result.sessions());
    }

    @Test void emptyInputsGiveValidEmptyResults() {
        assertTrue(run(List.of(window("18:00", "20:00", true)), List.of(), Set.of()).sessions().isEmpty());
        var noTime = run(List.of(), List.of(topic(1, 30)), Set.of());
        assertEquals("NO_AVAILABILITY", noTime.warnings().get(0).code());
        assertEquals(1, noTime.unscheduledActivities().size());
    }

    @Test void resultIsDeterministic() {
        var windows = List.of(window("08:00", "10:00", true), window("18:00", "21:00", true));
        var activities = List.of(topic(3, 45, 1L, 2L), topic(1, 60), topic(2, 45, 1L), task(7, 30, 3, null, null));
        assertEquals(run(windows, activities, Set.of()), run(windows, activities, Set.of()));
    }
}
