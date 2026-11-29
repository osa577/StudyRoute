package com.studyroute.backend.common.model;

import java.time.Instant;
import java.util.Objects;

/** Persisted learning topic; its ID represents a vertex in the graph. */
public record Topic(
        long topicId,
        long studentId,
        long subjectId,
        String topicName,
        String description,
        int estimatedMinutes,
        Instant createdAt,
        Instant updatedAt
) {
    public Topic {
        if (topicId <= 0 || studentId <= 0 || subjectId <= 0) {
            throw new IllegalArgumentException("Topic, student and subject IDs must be positive");
        }
        topicName = Objects.requireNonNull(topicName, "topicName").strip();
        if (topicName.isEmpty() || topicName.codePointCount(0, topicName.length()) > 150) {
            throw new IllegalArgumentException("Topic name must contain 1 to 150 characters");
        }
        if (estimatedMinutes <= 0) {
            throw new IllegalArgumentException("Estimated minutes must be positive");
        }
        description = description == null ? null : description.strip();
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
