package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.util.Comparator;
import java.util.Objects;

/**
 * Stable identity of a schedulable activity. Combining type and id prevents collisions between
 * equal numeric identifiers from different tables (algorithm-design.md section 27).
 */
public record ActivityKey(ActivityType type, long id) implements Comparable<ActivityKey> {
    private static final Comparator<ActivityKey> ORDER =
            Comparator.comparing(ActivityKey::type).thenComparingLong(ActivityKey::id);

    public ActivityKey {
        Objects.requireNonNull(type, "type");
        if (id <= 0) throw new IllegalArgumentException("Activity ID must be positive");
    }

    public static ActivityKey topic(long id) { return new ActivityKey(ActivityType.TOPIC, id); }
    public static ActivityKey task(long id) { return new ActivityKey(ActivityType.ACADEMIC_TASK, id); }
    public static ActivityKey recovery(long id) { return new ActivityKey(ActivityType.RECOVERY_ITEM, id); }

    @Override
    public int compareTo(ActivityKey other) {
        return ORDER.compare(this, other);
    }

    @Override
    public String toString() {
        return type + ":" + id;
    }
}
