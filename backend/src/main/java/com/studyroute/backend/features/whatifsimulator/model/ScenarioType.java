package com.studyroute.backend.features.whatifsimulator.model;

/** Supported what-if scenario categories (rest-api-contracts.md section 19.3). */
public enum ScenarioType {
    MISSED_SESSION,
    REDUCED_AVAILABILITY,
    INCREASED_AVAILABILITY,
    DEADLINE_CHANGE,
    COMBINED
}
