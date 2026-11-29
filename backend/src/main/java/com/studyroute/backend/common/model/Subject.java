package com.studyroute.backend.common.model;

import java.time.Instant;
import java.util.Objects;

/** Persisted academic subject belonging to a student. */
public record Subject(
        long subjectId,
        long studentId,
        String subjectName,
        String description,
        Instant createdAt,
        Instant updatedAt
) {
    public Subject {
        if (subjectId <= 0 || studentId <= 0) {
            throw new IllegalArgumentException("Subject and student IDs must be positive");
        }
        subjectName = Objects.requireNonNull(subjectName, "subjectName").strip();
        if (subjectName.isEmpty() || subjectName.codePointCount(0, subjectName.length()) > 150) {
            throw new IllegalArgumentException("Subject name must contain 1 to 150 characters");
        }
        description = description == null ? null : description.strip();
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
