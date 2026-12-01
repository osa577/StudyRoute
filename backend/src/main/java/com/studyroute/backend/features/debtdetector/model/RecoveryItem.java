package com.studyroute.backend.features.debtdetector.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Represents a recovery activity stored in MariaDB.
 */
public record RecoveryItem(

        long recoveryItemId,
        long studentId,
        long recoveryPlanId,
        long topicId,
        String activityTitle,
        String recommendation,
        String debtReason,
        int priorityKey,
        int estimatedMinutes,
        RecoveryItemStatus recoveryStatus,
        Instant completedAt,
        Instant createdAt,
        Instant updatedAt

) {

    public RecoveryItem {

        if (recoveryItemId < 0) {
            throw new IllegalArgumentException(
                    "Recovery item ID cannot be negative");
        }

        if (studentId <= 0
                || recoveryPlanId <= 0
                || topicId <= 0) {

            throw new IllegalArgumentException(
                    "Student, plan and topic IDs must be positive");
        }

        Objects.requireNonNull(
                activityTitle, "activityTitle");

        activityTitle = activityTitle.strip();

        if (activityTitle.isEmpty()
                || activityTitle.codePointCount(
                        0, activityTitle.length()) > 200) {

            throw new IllegalArgumentException(
                    "Activity title must contain 1 to 200 characters");
        }

        Objects.requireNonNull(
                recommendation, "recommendation");

        Objects.requireNonNull(
                debtReason, "debtReason");

        if (recommendation.isBlank()
                || debtReason.isBlank()) {

            throw new IllegalArgumentException(
                    "Recommendation and debt reason are required");
        }

        if (priorityKey < 0 || priorityKey > 1000) {

            throw new IllegalArgumentException(
                    "Priority key must be between 0 and 1000");
        }

        if (estimatedMinutes <= 0) {

            throw new IllegalArgumentException(
                    "Estimated minutes must be positive");
        }

        Objects.requireNonNull(
                recoveryStatus, "recoveryStatus");

        if ((recoveryStatus
                == RecoveryItemStatus.COMPLETED)
                != (completedAt != null)) {

            throw new IllegalArgumentException(
                    "Completion timestamp must match recovery status");
        }

        Objects.requireNonNull(
                createdAt, "createdAt");

        Objects.requireNonNull(
                updatedAt, "updatedAt");
    }

    public PriorityCategory priorityCategory() {

        return PriorityCategory.fromKey(priorityKey);
    }

    public boolean isActive() {

        return recoveryStatus == RecoveryItemStatus.PENDING
                || recoveryStatus
                == RecoveryItemStatus.IN_PROGRESS;
    }
}