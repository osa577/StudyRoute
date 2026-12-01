package com.studyroute.backend.features.debtdetector.model;

import java.time.Instant;

/**
 * Stores the calculated recovery priority
 * and its individual scoring components.
 */
public record RecoveryPriority(

        double urgencyScore,
        double importanceScore,
        double impactScore,
        Double confidenceDeficit,
        double weightedScore,
        int priorityKey,
        Instant earliestDeadline

) {

    public RecoveryPriority {

        validateScore(urgencyScore);
        validateScore(importanceScore);
        validateScore(impactScore);
        validateScore(weightedScore);

        if (confidenceDeficit != null) {
            validateScore(confidenceDeficit);
        }

        if (priorityKey < 0 || priorityKey > 1000) {
            throw new IllegalArgumentException(
                    "Priority key must be between 0 and 1000");
        }

        int expectedKey = (int) Math.round(
                1000 * (1 - weightedScore));

        if (priorityKey != expectedKey) {
            throw new IllegalArgumentException(
                    "Priority key does not match weighted score");
        }
    }

    private static void validateScore(double score) {

        if (!Double.isFinite(score)
                || score < 0
                || score > 1) {

            throw new IllegalArgumentException(
                    "Scores must be between 0 and 1");
        }
    }

    public PriorityCategory category() {

        return PriorityCategory.fromKey(priorityKey);
    }
}