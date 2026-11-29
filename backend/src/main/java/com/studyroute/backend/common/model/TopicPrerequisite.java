package com.studyroute.backend.common.model;

import java.time.Instant;
import java.util.Objects;

/** Directed edge: prerequisiteTopicId -> dependentTopicId. */
public record TopicPrerequisite(
        long studentId,
        long prerequisiteTopicId,
        long dependentTopicId,
        Instant createdAt
) {
    public TopicPrerequisite {
        if (studentId <= 0 || prerequisiteTopicId <= 0 || dependentTopicId <= 0) {
            throw new IllegalArgumentException("Student and topic IDs must be positive");
        }
        if (prerequisiteTopicId == dependentTopicId) {
            throw new IllegalArgumentException("A topic cannot be its own prerequisite");
        }
        Objects.requireNonNull(createdAt, "createdAt");
    }
}
