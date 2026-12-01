package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.time.LocalDate;
import java.util.Objects;

/** A student-local availability period used by the algorithms (no persistence identifiers). */
public record AvailabilityPeriod(LocalDate date, int startMinute, int endMinute, boolean preferred) {
    public AvailabilityPeriod {
        Objects.requireNonNull(date, "date");
        if (startMinute < 0 || startMinute > 1439 || endMinute < 1 || endMinute > 1440 || startMinute >= endMinute) {
            throw new IllegalArgumentException("Availability must satisfy 0 <= start < end <= 1440");
        }
    }

    public int minutes() {
        return endMinute - startMinute;
    }
}
