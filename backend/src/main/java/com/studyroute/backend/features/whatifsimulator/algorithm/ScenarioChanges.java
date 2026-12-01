package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Typed, validated hypothetical changes of one scenario. Immutable. */
public record ScenarioChanges(
        List<Long> missedSessionIds,
        List<AvailabilityOverride> availabilityOverrides,
        List<DeadlineOverride> deadlineOverrides
) {
    public ScenarioChanges {
        missedSessionIds = List.copyOf(missedSessionIds == null ? List.of() : missedSessionIds);
        availabilityOverrides = List.copyOf(availabilityOverrides == null ? List.of() : availabilityOverrides);
        deadlineOverrides = List.copyOf(deadlineOverrides == null ? List.of() : deadlineOverrides);
    }

    /** Complete hypothetical availability for one local date. An empty list means no study time that day. */
    public record AvailabilityOverride(LocalDate date, List<AvailabilityPeriod> periods) {
        public AvailabilityOverride {
            Objects.requireNonNull(date, "date");
            periods = List.copyOf(periods);
            for (AvailabilityPeriod period : periods) {
                if (!period.date().equals(date)) throw new IllegalArgumentException("Override period date mismatch");
            }
        }
    }

    public record DeadlineOverride(long taskId, Instant newDeadline) {
        public DeadlineOverride {
            if (taskId <= 0) throw new IllegalArgumentException("Task ID must be positive");
            Objects.requireNonNull(newDeadline, "newDeadline");
        }
    }

    public boolean hasMissedSessions() { return !missedSessionIds.isEmpty(); }
    public boolean hasAvailabilityChanges() { return !availabilityOverrides.isEmpty(); }
    public boolean hasDeadlineChanges() { return !deadlineOverrides.isEmpty(); }

    /** Changes that alter real academic records when accepted and therefore need explicit confirmation. */
    public boolean changesAcademicRecords() {
        return hasMissedSessions() || hasAvailabilityChanges() || hasDeadlineChanges();
    }

    public Map<LocalDate, List<AvailabilityPeriod>> overridesByDate() {
        Map<LocalDate, List<AvailabilityPeriod>> map = new LinkedHashMap<>();
        for (AvailabilityOverride override : availabilityOverrides) map.put(override.date(), override.periods());
        return map;
    }

    public Map<Long, Instant> deadlinesByTask() {
        Map<Long, Instant> map = new LinkedHashMap<>();
        for (DeadlineOverride override : deadlineOverrides) map.put(override.taskId(), override.newDeadline());
        return map;
    }
}
