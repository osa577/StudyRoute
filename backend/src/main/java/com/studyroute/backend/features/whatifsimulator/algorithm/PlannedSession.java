package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** A session proposed by the scheduler. Not persisted by the algorithm. */
public record PlannedSession(ActivityKey activity, Instant start, Instant end) {
    public PlannedSession {
        Objects.requireNonNull(activity, "activity");
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (!start.isBefore(end)) throw new IllegalArgumentException("Session must end after it starts");
    }

    public long minutes() {
        return Duration.between(start, end).toMinutes();
    }
}
