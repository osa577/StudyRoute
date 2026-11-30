package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Validated, immutable input for {@link SchedulingOperations#generateSchedule}.
 *
 * @param windows            chronological, non-overlapping UTC windows (from {@link AvailabilityProcessor})
 * @param activities         activities with remaining work; each key appears once
 * @param satisfiedTopicIds  topics whose prerequisite requirement is already met (actually completed)
 * @param planningEnd        end of the requested planning period, used for deadline-risk warnings
 * @param minSessionMinutes  smallest chunk worth scheduling unless less work remains
 */
public record SchedulingInput(
        List<TimeWindow> windows,
        List<SchedulingActivity> activities,
        Set<Long> satisfiedTopicIds,
        Instant planningEnd,
        int minSessionMinutes
) {
    public static final int DEFAULT_MIN_SESSION_MINUTES = 15;

    public SchedulingInput {
        windows = List.copyOf(windows);
        activities = List.copyOf(activities);
        satisfiedTopicIds = Set.copyOf(satisfiedTopicIds);
        Objects.requireNonNull(planningEnd, "planningEnd");
        if (minSessionMinutes < 1) throw new IllegalArgumentException("Minimum session must be positive");
        for (int i = 1; i < windows.size(); i++) {
            if (windows.get(i).start().isBefore(windows.get(i - 1).end())) {
                throw new IllegalArgumentException("Windows must be chronological and non-overlapping");
            }
        }
        Set<ActivityKey> keys = new HashSet<>();
        for (SchedulingActivity activity : activities) {
            if (!keys.add(activity.key())) throw new IllegalArgumentException("Duplicate activity " + activity.key());
        }
    }
}
