package com.studyroute.backend.common.model;

import java.time.Instant;
import java.util.Objects;

public record Student(
        long studentId,
        String fullName,
        String email,
        String timezone,
        Instant createdAt,
        Instant updatedAt
) {
    public Student {
        if (studentId <= 0) {
            throw new IllegalArgumentException("Student ID must be positive");
        }
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(timezone, "timezone");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
