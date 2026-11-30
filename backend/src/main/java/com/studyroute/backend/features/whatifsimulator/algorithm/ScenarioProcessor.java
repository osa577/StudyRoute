package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Builds the independent scenario state (algorithm-design.md sections 32-33).
 *
 * The original lists are never modified: availability is rebuilt as a new list, and activities with a
 * hypothetical deadline are replaced by new immutable copies. Missed session slots become blocked time.
 * Work from missed sessions needs no special handling: only COMPLETED sessions give credit, so the
 * caller's remaining-work calculation already returns that work to the activity pool.
 */
public final class ScenarioProcessor {
    private ScenarioProcessor() {}

    /** Hypothetical inputs ready for {@link AvailabilityProcessor#toWindows} and the scheduler. */
    public record ScenarioState(
            List<AvailabilityPeriod> periods,
            List<SchedulingActivity> activities,
            List<TimeWindow> blockedWindows
    ) {
        public ScenarioState {
            periods = List.copyOf(periods);
            activities = List.copyOf(activities);
            blockedWindows = List.copyOf(blockedWindows);
        }
    }

    /**
     * @param missedSlots time slots of the hypothetically missed sessions (already validated as belonging
     *                    to the base schedule)
     */
    public static ScenarioState apply(List<AvailabilityPeriod> originalPeriods,
                                      List<SchedulingActivity> originalActivities,
                                      ScenarioChanges changes,
                                      List<TimeWindow> missedSlots) {
        List<AvailabilityPeriod> periods = changes.hasAvailabilityChanges()
                ? AvailabilityProcessor.applyOverrides(originalPeriods, changes.overridesByDate())
                : List.copyOf(originalPeriods);

        Map<Long, Instant> deadlines = changes.deadlinesByTask();
        List<SchedulingActivity> activities = new ArrayList<>(originalActivities.size());
        for (SchedulingActivity activity : originalActivities) {
            boolean overridden = activity.key().type() == ActivityType.ACADEMIC_TASK
                    && deadlines.containsKey(activity.key().id());
            activities.add(overridden ? activity.withDeadline(deadlines.get(activity.key().id())) : activity);
        }
        return new ScenarioState(periods, activities, missedSlots);
    }
}
