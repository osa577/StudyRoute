package com.studyroute.backend.common.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * One available study period on a student-local calendar date.
 * Boundaries are minutes from local midnight; 1440 represents the end of the day (24:00).
 */
public record StudyAvailability(
        long availabilityId,
        long studentId,
        LocalDate availableDate,
        int startMinute,
        int endMinute,
        boolean preferred,
        Instant createdAt,
        Instant updatedAt
) {
    public static final int MINUTES_PER_DAY = 1440;

    public StudyAvailability {
        if (availabilityId <= 0 || studentId <= 0) {
            throw new IllegalArgumentException("Availability and student IDs must be positive");
        }
        Objects.requireNonNull(availableDate, "availableDate");
        if (!validBounds(startMinute, endMinute)) {
            throw new IllegalArgumentException("Availability must satisfy 0 <= start < end <= 1440");
        }
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public int availableMinutes() {
        return endMinute - startMinute;
    }

    public static boolean validBounds(int startMinute, int endMinute) {
        return startMinute >= 0 && startMinute <= MINUTES_PER_DAY - 1
                && endMinute >= 1 && endMinute <= MINUTES_PER_DAY
                && startMinute < endMinute;
    }
}
