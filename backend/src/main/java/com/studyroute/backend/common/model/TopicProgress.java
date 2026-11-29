package com.studyroute.backend.common.model;

import com.studyroute.backend.common.model.enums.CompletionStatus;
import java.time.Instant;
import java.util.Objects;

/** Persisted progress for one student-owned topic. Missing rows are handled by the service. */
public record TopicProgress(
        long studentId,
        long topicId,
        CompletionStatus completionStatus,
        Integer confidenceLevel,
        Instant completedAt,
        Instant updatedAt
) {
    public TopicProgress {
        if (studentId <= 0 || topicId <= 0) {
            throw new IllegalArgumentException("Student and topic IDs must be positive");
        }
        Objects.requireNonNull(completionStatus, "completionStatus");
        if (confidenceLevel != null && (confidenceLevel < 0 || confidenceLevel > 100)) {
            throw new IllegalArgumentException("Confidence must be between 0 and 100");
        }
        if ((completionStatus == CompletionStatus.COMPLETED) != (completedAt != null)) {
            throw new IllegalArgumentException("Only completed topics must have a completion timestamp");
        }
        Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
