package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable scheduler input for one academic activity.
 *
 * @param topicId              related topic, or null for a task without a topic
 * @param remainingMinutes     estimated minutes still to study (already reduced by completed sessions)
 * @param deadline             hard deadline (sessions must end at or before it), or null
 * @param basePriority         0..1000, smaller = more important (deadline urgency is added later)
 * @param prerequisiteTopicIds topics that must be completed or fully scheduled before this activity starts
 */
public record SchedulingActivity(
        ActivityKey key,
        String title,
        Long topicId,
        int remainingMinutes,
        Instant deadline,
        int basePriority,
        Set<Long> prerequisiteTopicIds
) {
    public SchedulingActivity {
        Objects.requireNonNull(key, "key");
        title = Objects.requireNonNull(title, "title");
        if (remainingMinutes < 0) throw new IllegalArgumentException("Remaining minutes must not be negative");
        if (basePriority < 0 || basePriority > 1000) throw new IllegalArgumentException("Priority must be 0..1000");
        prerequisiteTopicIds = Set.copyOf(Objects.requireNonNull(prerequisiteTopicIds, "prerequisiteTopicIds"));
        if (key.type() == ActivityType.TOPIC && !Objects.equals(topicId, key.id())) {
            throw new IllegalArgumentException("A topic activity must reference its own topic");
        }
    }

    /** Returns a copy with a hypothetical deadline; the original record is never modified. */
    public SchedulingActivity withDeadline(Instant newDeadline) {
        return new SchedulingActivity(key, title, topicId, remainingMinutes, newDeadline, basePriority,
                prerequisiteTopicIds);
    }
}
