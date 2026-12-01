package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** An absolute (UTC) interval in which study may be scheduled. End is exclusive. */
public record TimeWindow(Instant start, Instant end, boolean preferred) {
    public TimeWindow {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (!start.isBefore(end)) throw new IllegalArgumentException("Window must end after it starts");
    }

    public long minutes() {
        return Duration.between(start, end).toMinutes();
    }

    public boolean overlaps(Instant otherStart, Instant otherEnd) {
        return start.isBefore(otherEnd) && otherStart.isBefore(end);
    }

    public boolean contains(Instant otherStart, Instant otherEnd) {
        return !otherStart.isBefore(start) && !otherEnd.isAfter(end);
    }
}
