package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;

/**
 * Priority keys for scheduling. Smaller key = higher priority (shared standard, algorithm-design 39.1).
 *
 * Base key (0..1000):
 *   ACADEMIC_TASK  (priorityLevel - 1) x 200   -> 1 Critical = 0 ... 5 Very Low = 800
 *   RECOVERY_ITEM  priority key calculated by the Debt Detector
 *   TOPIC          700 - min(200, 40 x direct dependents)   (foundations that unlock more topics go first)
 *
 * Deadline urgency is recalculated at every selection, using slack = minutes until the deadline minus the
 * remaining work: slack <= 0 -> -400, <= 1 day -> -300, <= 3 days -> -200, <= 7 days -> -100.
 *
 * Equal keys: earlier deadline, no deadline last, then activity type, then lower id (deterministic).
 */
public final class ActivityPriority {
    public static final int TOPIC_BASE = 700;

    private ActivityPriority() {}

    public static int taskBase(int priorityLevel) {
        if (priorityLevel < 1 || priorityLevel > 5) throw new IllegalArgumentException("Priority level must be 1..5");
        return (priorityLevel - 1) * 200;
    }

    public static int topicBase(int directDependents) {
        return TOPIC_BASE - Math.min(200, 40 * Math.max(0, directDependents));
    }

    public static int recoveryBase(int priorityKey) {
        return Math.max(0, Math.min(1000, priorityKey));
    }

    public static int effectiveKey(SchedulingActivity activity, int remainingMinutes, Instant at) {
        int key = activity.basePriority();
        if (activity.deadline() != null) {
            long slack = Duration.between(at, activity.deadline()).toMinutes() - remainingMinutes;
            if (slack <= 0) key -= 400;
            else if (slack <= 1_440) key -= 300;
            else if (slack <= 3 * 1_440) key -= 200;
            else if (slack <= 7 * 1_440) key -= 100;
        }
        return Math.max(0, key);
    }

    /** Candidate snapshot inserted into the heap for one selection step. */
    public record Candidate(SchedulingActivity activity, int key) {}

    public static final Comparator<Candidate> ORDER = Comparator
            .comparingInt(Candidate::key)
            .thenComparing(c -> c.activity().deadline(), Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(c -> c.activity().key());
}
