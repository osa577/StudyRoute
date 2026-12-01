package com.studyroute.backend.features.whatifsimulator.algorithm;

/**
 * Work that could not be placed. The scheduler never drops work silently.
 *
 * @param reasonCode PREREQUISITE_BLOCKED, DEADLINE_CONFLICT or INSUFFICIENT_AVAILABILITY
 */
public record UnscheduledActivity(
        ActivityKey activity,
        String title,
        int remainingMinutes,
        int scheduledMinutes,
        String reasonCode,
        String reason
) {}
