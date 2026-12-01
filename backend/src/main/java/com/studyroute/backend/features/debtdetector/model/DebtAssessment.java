package com.studyroute.backend.features.debtdetector.model;

import com.studyroute.backend.common.model.enums.CompletionStatus;
import java.util.List;
import java.util.Objects;

/**
 * Represents a foundational topic identified
 * as learning debt.
 */
public record DebtAssessment(
        long topicId,
        long subjectId,
        String topicName,
        int estimatedMinutes,
        CompletionStatus completionStatus,
        Integer confidenceLevel,
        List<DebtReason> reasons,
        List<Long> affectedTopicIds
) {

    public DebtAssessment {

        if (topicId <= 0 || subjectId <= 0) {
            throw new IllegalArgumentException(
                    "Topic and subject IDs must be positive");
        }

        if (estimatedMinutes <= 0) {
            throw new IllegalArgumentException(
                    "Estimated minutes must be positive");
        }

        Objects.requireNonNull(topicName, "topicName");

        Objects.requireNonNull(
                completionStatus, "completionStatus");

        if (confidenceLevel != null
                && (confidenceLevel < 0
                || confidenceLevel > 100)) {

            throw new IllegalArgumentException(
                    "Confidence must be between 0 and 100");
        }

        reasons = List.copyOf(reasons);
        affectedTopicIds = List.copyOf(affectedTopicIds);

        if (reasons.isEmpty()) {
            throw new IllegalArgumentException(
                    "Debt assessment requires a reason");
        }

        if (affectedTopicIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "Debt must affect at least one topic");
        }
    }

    public int impactCount() {
        return affectedTopicIds.size();
    }

    public boolean requiresCompletion() {
        return reasons.contains(
                DebtReason.INCOMPLETE_FOUNDATION);
    }

    public boolean requiresRevision() {
        return reasons.contains(
                DebtReason.LOW_CONFIDENCE);
    }
}