package com.studyroute.backend.features.whatifsimulator.model;

import java.time.Instant;
import java.util.Objects;

/** A proposed alternative session. Stored separately so the original schedule is never modified. */
public record SimulationSession(
        long simulationSessionId,
        long studentId,
        long scenarioId,
        Long sourceSessionId,
        Long topicId,
        Long taskId,
        Long recoveryItemId,
        Instant proposedStart,
        Instant proposedEnd,
        String changeReason,
        Instant createdAt
) {
    public SimulationSession {
        if (simulationSessionId <= 0 || studentId <= 0 || scenarioId <= 0) {
            throw new IllegalArgumentException("Simulation session, student and scenario IDs must be positive");
        }
        int references = (topicId == null ? 0 : 1) + (taskId == null ? 0 : 1) + (recoveryItemId == null ? 0 : 1);
        if (references != 1) throw new IllegalArgumentException("A session must reference exactly one activity");
        Objects.requireNonNull(proposedStart, "proposedStart");
        Objects.requireNonNull(proposedEnd, "proposedEnd");
        if (!proposedStart.isBefore(proposedEnd)) throw new IllegalArgumentException("Session must end after it starts");
        Objects.requireNonNull(createdAt, "createdAt");
    }
}
