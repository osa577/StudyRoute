package com.studyroute.backend.features.whatifsimulator.algorithm;

import static com.studyroute.backend.features.whatifsimulator.algorithm.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ScheduleValidatorTest {
    private final SchedulingInput input = input(List.of(window("18:00", "21:00", true)),
            List.of(topic(1, 60), topic(2, 60, 1L), task(10, 60, 2, at("20:00"), null)), Set.of());

    private static PlannedSession s(ActivityKey key, String from, String to) {
        return new PlannedSession(key, at(from), at(to));
    }

    @Test void validScheduleHasNoViolations() {
        assertEquals(List.of(), ScheduleValidator.validate(List.of(
                s(ActivityKey.topic(1), "18:00", "19:00"), s(ActivityKey.task(10), "19:00", "20:00"),
                s(ActivityKey.topic(2), "20:00", "21:00")), input));
    }

    @Test void overlapIsReported() {
        var violations = ScheduleValidator.validate(List.of(
                s(ActivityKey.topic(1), "18:00", "19:00"), s(ActivityKey.task(10), "18:30", "19:30")), input);
        assertTrue(violations.stream().anyMatch(v -> v.contains("overlap")));
    }

    @Test void outsideAvailabilityIsReported() {
        var violations = ScheduleValidator.validate(List.of(s(ActivityKey.topic(1), "17:00", "18:00")), input);
        assertTrue(violations.stream().anyMatch(v -> v.contains("outside available")));
    }

    @Test void deadlineViolationIsReported() {
        var violations = ScheduleValidator.validate(List.of(s(ActivityKey.task(10), "19:30", "20:30")), input);
        assertTrue(violations.stream().anyMatch(v -> v.contains("deadline")));
    }

    @Test void dependentBeforePrerequisiteIsReported() {
        var violations = ScheduleValidator.validate(List.of(
                s(ActivityKey.topic(2), "18:00", "19:00"), s(ActivityKey.topic(1), "19:00", "20:00")), input);
        assertTrue(violations.stream().anyMatch(v -> v.contains("prerequisite")));
    }

    @Test void partlyScheduledPrerequisiteIsReported() {
        var violations = ScheduleValidator.validate(List.of(
                s(ActivityKey.topic(1), "18:00", "18:30"), s(ActivityKey.topic(2), "19:00", "20:00")), input);
        assertTrue(violations.stream().anyMatch(v -> v.contains("prerequisite")));
    }

    @Test void overSchedulingIsReported() {
        var violations = ScheduleValidator.validate(List.of(s(ActivityKey.topic(1), "18:00", "20:00")), input);
        assertTrue(violations.stream().anyMatch(v -> v.contains("more time")));
    }
}
