package com.studyroute.backend.features.whatifsimulator.service;

import static com.studyroute.backend.features.whatifsimulator.service.FakeSimulatorData.*;
import static org.junit.jupiter.api.Assertions.*;

import com.studyroute.backend.common.model.StudySchedule;
import com.studyroute.backend.common.model.StudySession;
import com.studyroute.backend.common.model.enums.ScheduleStatus;
import com.studyroute.backend.common.model.enums.SessionStatus;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.*;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** Service-level tests of availability, scheduling and the what-if lifecycle on in-memory data. */
class SimulatorServicesTest {
    private FakeSimulatorData data;

    @BeforeEach void setup() {
        data = new FakeSimulatorData();
        data.topic(STUDENT, 101, 60);
        data.topic(STUDENT, 102, 60);
        data.edge(STUDENT, 101, 102);
        data.availability(STUDENT, 0, 1080, 1200, true);   // Dec 1, 18:00-20:00
        data.availability(STUDENT, 1, 1080, 1200, true);   // Dec 2, 18:00-20:00
        data.topic(OTHER, 201, 30);
    }

    private static void error(String code, Executable action) {
        SimulatorException ex = assertThrows(SimulatorException.class, action);
        assertEquals(code, ex.getCode());
    }

    private GeneratedScheduleView generate() {
        return data.scheduleService.generate(STUDENT, new GenerateScheduleRequest("Week 1", DAY, DAY.plusDays(6), null, null, null));
    }

    private ScheduleView activate(long scheduleId) {
        int version = data.schedules.get(scheduleId).version();
        return data.scheduleService.updateStatus(STUDENT, scheduleId, new ScheduleStatusRequest("ACTIVE", version));
    }

    private ScenarioView missedScenario(long baseId, long missedSessionId) {
        int version = data.schedules.get(baseId).version();
        return data.simulationService.create(STUDENT, new CreateScenarioRequest(baseId, version, "Missed Monday",
                "MISSED_SESSION", null, new ChangesRequest(List.of(missedSessionId), null, null)));
    }

    /** Snapshot of everything the simulator must not change before acceptance. */
    private Map<String, Object> realState() {
        Map<String, Object> state = new HashMap<>();
        state.put("schedules", new HashMap<>(data.schedules));
        state.put("sessions", new HashMap<>(data.sessions));
        state.put("availability", new HashMap<>(data.availability));
        return state;
    }

    // ---------- availability ----------

    @Test void overlappingAvailabilityIsRejectedAdjacentIsAllowed() {
        error("AVAILABILITY_CONFLICT", () -> data.availabilityService.create(STUDENT,
                new AvailabilityRequest(DAY, 1140, 1260, false)));
        var adjacent = data.availabilityService.create(STUDENT, new AvailabilityRequest(DAY, 1200, 1260, false));
        assertEquals(60, adjacent.availableMinutes());
    }

    @Test void availabilityValidation() {
        error("VALIDATION_ERROR", () -> data.availabilityService.create(STUDENT, new AvailabilityRequest(DAY, 600, 600, true)));
        error("VALIDATION_ERROR", () -> data.availabilityService.create(STUDENT, new AvailabilityRequest(DAY, 0, 1441, true)));
        error("VALIDATION_ERROR", () -> data.availabilityService.create(STUDENT, new AvailabilityRequest(DAY.minusDays(1), 60, 120, true)));
        assertEquals(1440, data.availabilityService.create(STUDENT, new AvailabilityRequest(DAY.plusDays(3), 1380, 1440, false)).endMinute());
    }

    @Test void availabilityOfAnotherStudentIsNotVisible() {
        long foreign = data.availability(OTHER, 0, 600, 700, false);
        error("RESOURCE_NOT_FOUND", () -> data.availabilityService.get(STUDENT, foreign));
        error("RESOURCE_NOT_FOUND", () -> data.availabilityService.delete(STUDENT, foreign));
    }

    // ---------- schedules ----------

    @Test void generatedDraftRespectsPrerequisitesAndAvailability() {
        var view = generate();
        assertEquals("DRAFT", view.scheduleStatus());
        assertEquals(2, view.sessions().size());
        assertEquals(Long.valueOf(101), view.sessions().get(0).topicId());
        assertEquals(Instant.parse("2026-12-01T18:00:00Z"), view.sessions().get(0).startsAt());
        assertEquals(Long.valueOf(102), view.sessions().get(1).topicId());
        assertEquals(120, view.scheduledMinutes());
        assertTrue(view.warnings().stream().anyMatch(w -> w.code().equals("INTEGRATION_PENDING")));
    }

    @Test void activationArchivesThePreviousActiveSchedule() {
        long first = generate().scheduleId();
        activate(first);
        long second = generate().scheduleId();
        activate(second);
        assertEquals(ScheduleStatus.ARCHIVED, data.schedules.get(first).scheduleStatus());
        assertEquals(ScheduleStatus.ACTIVE, data.schedules.get(second).scheduleStatus());
        error("SCHEDULE_CONFLICT", () -> data.scheduleService.updateStatus(STUDENT, second, new ScheduleStatusRequest("ARCHIVED", 1)));
    }

    @Test void activationIsRejectedWhenAvailabilityWasRemoved() {
        long id = generate().scheduleId();
        data.availability.clear();
        error("SCHEDULE_CONFLICT", () -> activate(id));
        assertEquals(ScheduleStatus.DRAFT, data.schedules.get(id).scheduleStatus());
    }

    @Test void sessionStatusRules() {
        long id = generate().scheduleId();
        activate(id);
        StudySession first = data.scheduleRepo.findSessions(STUDENT, id).get(0);
        int version = data.schedules.get(id).version();
        error("INVALID_STATE_TRANSITION", () -> data.scheduleService.updateSessionStatus(STUDENT, first.sessionId(),
                new SessionStatusRequest("COMPLETED", version)));          // not started yet
        data.now = Instant.parse("2026-12-01T19:00:00Z");
        var updated = data.scheduleService.updateSessionStatus(STUDENT, first.sessionId(), new SessionStatusRequest("COMPLETED", version));
        assertEquals("COMPLETED", updated.session().sessionStatus());
        assertEquals(version + 1, updated.scheduleVersion());
        error("SCHEDULE_CONFLICT", () -> data.scheduleService.updateSessionStatus(STUDENT, first.sessionId(),
                new SessionStatusRequest("MISSED", version)));
        error("INVALID_STATE_TRANSITION", () -> data.scheduleService.updateSessionStatus(STUDENT, first.sessionId(),
                new SessionStatusRequest("MISSED", version + 1)));
    }

    // ---------- what-if lifecycle ----------

    @Test void generateAndDiscardNeverChangeRealData() {
        long base = generate().scheduleId();
        activate(base);
        StudySession monday = data.scheduleRepo.findSessions(STUDENT, base).get(0);
        var before = realState();

        long scenario = missedScenario(base, monday.sessionId()).scenarioId();
        var generated = data.simulationService.generate(STUDENT, scenario);
        assertEquals("GENERATED", generated.scenarioStatus());
        assertEquals("Rescheduled due to missed session", generated.simulatedSessions().get(0).changeReason());
        assertEquals(Long.valueOf(monday.sessionId()), generated.simulatedSessions().get(0).sourceSessionId());
        assertEquals(Instant.parse("2026-12-01T19:00:00Z"), generated.simulatedSessions().get(0).proposedStart());
        var comparison = data.simulationService.comparison(STUDENT, scenario);
        assertFalse(comparison.applied());
        assertEquals(2, comparison.differences().rescheduledSessions());
        assertEquals(before, realState());

        data.simulationService.discard(STUDENT, scenario);
        assertEquals("DISCARDED", data.simulationService.get(STUDENT, scenario).scenarioStatus());
        assertEquals(before, realState());
        error("INVALID_STATE_TRANSITION", () -> data.simulationService.discard(STUDENT, scenario));
        error("INVALID_STATE_TRANSITION", () -> data.simulationService.generate(STUDENT, scenario));
    }

    @Test void acceptCreatesRevisedActiveScheduleAndPreservesTheOriginal() {
        long base = generate().scheduleId();
        activate(base);
        StudySession monday = data.scheduleRepo.findSessions(STUDENT, base).get(0);
        long scenario = missedScenario(base, monday.sessionId()).scenarioId();
        data.simulationService.generate(STUDENT, scenario);
        int version = data.schedules.get(base).version();

        error("VALIDATION_ERROR", () -> data.simulationService.accept(STUDENT, scenario, new AcceptScenarioRequest(version, false)));
        var accepted = data.simulationService.accept(STUDENT, scenario, new AcceptScenarioRequest(version, true));

        StudySchedule revised = data.schedules.get(accepted.acceptedScheduleId());
        assertEquals(ScheduleStatus.ACTIVE, revised.scheduleStatus());
        assertEquals(ScheduleStatus.ARCHIVED, data.schedules.get(base).scheduleStatus());
        assertEquals(SessionStatus.MISSED, data.sessions.get(monday.sessionId()).sessionStatus());
        assertEquals(2, data.scheduleRepo.findSessions(STUDENT, base).size());              // history kept
        var revisedSessions = data.scheduleRepo.findSessions(STUDENT, revised.scheduleId());
        assertEquals(Instant.parse("2026-12-01T19:00:00Z"), revisedSessions.get(0).startsAt());
        assertEquals("ACCEPTED", data.simulationService.get(STUDENT, scenario).scenarioStatus());
        assertTrue(data.simulationService.comparison(STUDENT, scenario).applied());
        error("INVALID_STATE_TRANSITION", () -> data.simulationService.accept(STUDENT, scenario, new AcceptScenarioRequest(version + 1, true)));
        error("INVALID_STATE_TRANSITION", () -> data.simulationService.discard(STUDENT, scenario));
    }

    @Test void staleScenarioIsRejectedWithoutChanges() {
        long base = generate().scheduleId();
        activate(base);
        StudySession monday = data.scheduleRepo.findSessions(STUDENT, base).get(0);
        long scenario = missedScenario(base, monday.sessionId()).scenarioId();
        data.simulationService.generate(STUDENT, scenario);
        int version = data.schedules.get(base).version();

        error("STALE_SIMULATION", () -> data.simulationService.accept(STUDENT, scenario, new AcceptScenarioRequest(version - 1, true)));

        data.availability(STUDENT, 2, 600, 700, false);                 // academic data changed after generation
        var before = realState();
        error("STALE_SIMULATION", () -> data.simulationService.accept(STUDENT, scenario, new AcceptScenarioRequest(version, true)));
        assertEquals(before, realState());
        assertEquals("GENERATED", data.simulationService.get(STUDENT, scenario).scenarioStatus());
    }

    @Test void sessionUpdateOnBaseMakesScenarioStale() {
        long base = generate().scheduleId();
        activate(base);
        var sessions = data.scheduleRepo.findSessions(STUDENT, base);
        long scenario = missedScenario(base, sessions.get(1).sessionId()).scenarioId();
        data.now = Instant.parse("2026-12-01T18:30:00Z");
        data.scheduleService.updateSessionStatus(STUDENT, sessions.get(0).sessionId(),
                new SessionStatusRequest("CANCELLED", data.schedules.get(base).version()));
        error("STALE_SIMULATION", () -> data.simulationService.generate(STUDENT, scenario));
    }

    @Test void reducedAvailabilityScenarioAppliesOnlyAfterConfirmedAcceptance() {
        long base = generate().scheduleId();
        activate(base);
        int version = data.schedules.get(base).version();
        var reduced = new ChangesRequest(null, List.of(new AvailabilityOverrideRequest(DAY.plusDays(1),
                List.of(new PeriodRequest(1080, 1110, true)))), null);
        long scenario = data.simulationService.create(STUDENT, new CreateScenarioRequest(base, version, "Busy Tuesday",
                "REDUCED_AVAILABILITY", "Only 30 minutes", reduced)).scenarioId();
        var generated = data.simulationService.generate(STUDENT, scenario);
        assertEquals(2, generated.simulatedSessions().size());          // both fit on Monday 18:00-20:00
        assertEquals(2, data.availabilityRepo.findByDate(STUDENT, DAY.plusDays(1)).get(0).availableMinutes() / 60);

        data.simulationService.accept(STUDENT, scenario, new AcceptScenarioRequest(version, true));
        var tuesday = data.availabilityRepo.findByDate(STUDENT, DAY.plusDays(1));
        assertEquals(1, tuesday.size());
        assertEquals(1110, tuesday.get(0).endMinute());
    }

    @Test void scenarioValidation() {
        long base = generate().scheduleId();
        int version = data.schedules.get(base).version();
        var addTime = new ChangesRequest(null, List.of(new AvailabilityOverrideRequest(DAY.plusDays(1),
                List.of(new PeriodRequest(1080, 1260, true)))), null);
        error("VALIDATION_ERROR", () -> data.simulationService.create(STUDENT,
                new CreateScenarioRequest(base, version, "x", "REDUCED_AVAILABILITY", null, addTime)));
        error("VALIDATION_ERROR", () -> data.simulationService.create(STUDENT,
                new CreateScenarioRequest(base, version, "x", "MISSED_SESSION", null, addTime)));
        error("VALIDATION_ERROR", () -> data.simulationService.create(STUDENT,
                new CreateScenarioRequest(base, version, "x", "MISSED_SESSION", null, new ChangesRequest(List.of(999999L), null, null))));
        error("VALIDATION_ERROR", () -> data.simulationService.create(STUDENT,
                new CreateScenarioRequest(base, version, "x", "DEADLINE_CHANGE", null,
                        new ChangesRequest(null, null, List.of(new DeadlineOverrideRequest(5L, Instant.parse("2026-12-03T00:00:00Z")))))));
        error("VALIDATION_ERROR", () -> data.simulationService.create(STUDENT,
                new CreateScenarioRequest(base, version, " ", "INCREASED_AVAILABILITY", null, addTime)));
        error("STALE_SIMULATION", () -> data.simulationService.create(STUDENT,
                new CreateScenarioRequest(base, version + 5, "x", "INCREASED_AVAILABILITY", null, addTime)));
        assertEquals("DRAFT", data.simulationService.create(STUDENT,
                new CreateScenarioRequest(base, version, "More time", "INCREASED_AVAILABILITY", null, addTime)).scenarioStatus());
    }

    @Test void otherStudentsCannotSeeOrUseScenarios() {
        long base = generate().scheduleId();
        long scenario = missedScenario(base, data.scheduleRepo.findSessions(STUDENT, base).get(0).sessionId()).scenarioId();
        error("RESOURCE_NOT_FOUND", () -> data.simulationService.get(OTHER, scenario));
        error("RESOURCE_NOT_FOUND", () -> data.simulationService.generate(OTHER, scenario));
        error("RESOURCE_NOT_FOUND", () -> data.simulationService.discard(OTHER, scenario));
        error("RESOURCE_NOT_FOUND", () -> data.simulationService.create(OTHER, new CreateScenarioRequest(base, 1, "x",
                "MISSED_SESSION", null, new ChangesRequest(List.of(1L), null, null))));
        assertTrue(data.simulationService.list(OTHER).isEmpty());
    }
}
