package com.studyroute.backend.features.whatifsimulator.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Persisted what-if scenario. The JSON strings are raw stored values: services convert them through
 * ScenarioJsonCodec, which validates every field, before any algorithm uses them.
 */
public record SimulationScenario(
        long scenarioId,
        long studentId,
        long baseScheduleId,
        Long acceptedScheduleId,
        int baseScheduleVersion,
        String scenarioName,
        ScenarioType scenarioType,
        String description,
        String changesJson,
        String resultSummaryJson,
        ScenarioStatus scenarioStatus,
        Instant createdAt,
        Instant acceptedAt
) {
    public SimulationScenario {
        if (scenarioId <= 0 || studentId <= 0 || baseScheduleId <= 0) {
            throw new IllegalArgumentException("Scenario, student and schedule IDs must be positive");
        }
        if (baseScheduleVersion < 1) throw new IllegalArgumentException("Base schedule version must be at least 1");
        Objects.requireNonNull(scenarioName, "scenarioName");
        Objects.requireNonNull(scenarioType, "scenarioType");
        Objects.requireNonNull(changesJson, "changesJson");
        Objects.requireNonNull(scenarioStatus, "scenarioStatus");
        Objects.requireNonNull(createdAt, "createdAt");
        boolean accepted = scenarioStatus == ScenarioStatus.ACCEPTED;
        if (accepted != (acceptedScheduleId != null) || accepted != (acceptedAt != null)) {
            throw new IllegalArgumentException("Only accepted scenarios have an accepted schedule and timestamp");
        }
    }
}
