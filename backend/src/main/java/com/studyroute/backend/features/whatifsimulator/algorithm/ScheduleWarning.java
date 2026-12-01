package com.studyroute.backend.features.whatifsimulator.algorithm;

/** Non-fatal scheduling message, e.g. DEADLINE_RISK, NO_AVAILABILITY or INTEGRATION_PENDING. */
public record ScheduleWarning(String code, String message) {}
