package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Constraint-aware greedy scheduler (algorithm-design.md section 29).
 *
 * Walks the availability windows chronologically. At each point in time it builds a min-heap of the
 * activities that are eligible right now and extracts the most urgent one:
 *  - eligible = remaining work, every prerequisite topic actually completed or projected complete
 *    (its whole remaining workload already scheduled to finish at or before this time), deadline not passed;
 *  - the session length is min(remaining work, rest of the window, time left before the deadline);
 *  - a TOPIC becomes "projected complete" when its last minute is scheduled. This is a planning forecast
 *    only and never changes real progress;
 *  - non-preferred windows are only used for deadline work, or when later preferred windows cannot absorb
 *    all remaining work (soft preference constraint).
 * Anything left over is reported as an unscheduled activity with a reason.
 *
 * Complexity, with A activities, W windows and S produced sessions:
 * each selection step either produces a session (at most S + W steps, because a session ends either at
 * the end of a window or when an activity finishes) or excludes one activity from the current window
 * (at most A per window). Each step builds a heap in O(A log A) and checks prerequisites in O(P),
 * P = prerequisite references. Total O((S + W x A) x (A log A + P)) time, O(A + S) extra space.
 * Not globally optimal; it guarantees valid sessions and explicit reporting of what does not fit.
 */
public final class SchedulingEngine implements SchedulingOperations {

    @Override
    public ScheduleResult generateSchedule(SchedulingInput input) {
        List<SchedulingActivity> activities = input.activities();
        Map<ActivityKey, Integer> remaining = new HashMap<>();
        Map<ActivityKey, Integer> scheduled = new HashMap<>();
        Map<Long, Instant> projectedComplete = new HashMap<>();
        Set<Long> satisfied = input.satisfiedTopicIds();
        long totalRemaining = 0;
        for (SchedulingActivity activity : activities) {
            remaining.put(activity.key(), activity.remainingMinutes());
            scheduled.put(activity.key(), 0);
            totalRemaining += activity.remainingMinutes();
            // A topic activity with no remaining work counts as projected complete from the start.
            if (activity.key().type() == ActivityType.TOPIC && activity.remainingMinutes() == 0) {
                projectedComplete.put(activity.topicId(), Instant.MIN);
            }
        }

        List<TimeWindow> windows = input.windows();
        long[] preferredAfter = suffixPreferredMinutes(windows);
        List<PlannedSession> sessions = new ArrayList<>();

        for (int w = 0; w < windows.size(); w++) {
            TimeWindow window = windows.get(w);
            Instant now = window.start();
            Set<ActivityKey> excluded = new HashSet<>();
            while (now.isBefore(window.end())) {
                MinPriorityQueue<ActivityPriority.Candidate> heap = new BinaryMinHeap<>(ActivityPriority.ORDER);
                for (SchedulingActivity activity : activities) {
                    int left = remaining.get(activity.key());
                    if (left == 0 || excluded.contains(activity.key())) continue;
                    if (!prerequisitesMet(activity, now, satisfied, projectedComplete)) continue;
                    if (activity.deadline() != null && !now.isBefore(activity.deadline())) continue;
                    if (!window.preferred() && activity.deadline() == null && preferredAfter[w] >= totalRemaining) continue;
                    heap.insert(new ActivityPriority.Candidate(activity, ActivityPriority.effectiveKey(activity, left, now)));
                }
                if (heap.isEmpty()) break;

                SchedulingActivity selected = heap.extractMin().activity();
                int left = remaining.get(selected.key());
                long limit = Duration.between(now, window.end()).toMinutes();
                if (selected.deadline() != null) {
                    limit = Math.min(limit, Duration.between(now, selected.deadline()).toMinutes());
                }
                int duration = (int) Math.min(left, limit);
                if (duration <= 0 || duration < Math.min(input.minSessionMinutes(), left)) {
                    excluded.add(selected.key());   // cannot fit a meaningful chunk here; try others
                    continue;
                }

                Instant end = now.plus(Duration.ofMinutes(duration));
                appendOrMerge(sessions, new PlannedSession(selected.key(), now, end));
                remaining.put(selected.key(), left - duration);
                scheduled.merge(selected.key(), duration, Integer::sum);
                totalRemaining -= duration;
                if (selected.key().type() == ActivityType.TOPIC && left - duration == 0) {
                    projectedComplete.put(selected.topicId(), end);
                }
                now = end;
            }
        }

        List<UnscheduledActivity> unscheduled = new ArrayList<>();
        List<ScheduleWarning> warnings = new ArrayList<>();
        Set<Long> knownTopicActivities = new HashSet<>();
        for (SchedulingActivity activity : activities) {
            if (activity.key().type() == ActivityType.TOPIC) knownTopicActivities.add(activity.topicId());
        }
        for (SchedulingActivity activity : activities) {
            int left = remaining.get(activity.key());
            if (left == 0) continue;
            unscheduled.add(explain(activity, left, scheduled.get(activity.key()), satisfied, projectedComplete,
                    knownTopicActivities));
            if (activity.deadline() != null && !activity.deadline().isAfter(input.planningEnd())) {
                warnings.add(new ScheduleWarning("DEADLINE_RISK", "\"" + activity.title() + "\" needs " + left
                        + " more minute(s) that cannot be scheduled before its deadline " + activity.deadline() + "."));
            }
        }
        if (windows.isEmpty() && !activities.isEmpty()) {
            warnings.add(new ScheduleWarning("NO_AVAILABILITY",
                    "No future study availability exists in the selected period."));
        }
        return new ScheduleResult(sessions, unscheduled, warnings);
    }

    private static boolean prerequisitesMet(SchedulingActivity activity, Instant now, Set<Long> satisfied,
                                            Map<Long, Instant> projectedComplete) {
        for (Long prerequisite : activity.prerequisiteTopicIds()) {
            if (satisfied.contains(prerequisite)) continue;
            Instant done = projectedComplete.get(prerequisite);
            if (done == null || done.isAfter(now)) return false;
        }
        return true;
    }

    private static UnscheduledActivity explain(SchedulingActivity activity, int left, int done, Set<Long> satisfied,
                                               Map<Long, Instant> projectedComplete, Set<Long> knownTopicActivities) {
        Set<Long> blocking = new TreeSet<>();
        for (Long prerequisite : activity.prerequisiteTopicIds()) {
            if (!satisfied.contains(prerequisite) && !projectedComplete.containsKey(prerequisite)) blocking.add(prerequisite);
        }
        if (!blocking.isEmpty()) {
            boolean outsidePlan = false;
            for (Long topic : blocking) if (!knownTopicActivities.contains(topic)) outsidePlan = true;
            return new UnscheduledActivity(activity.key(), activity.title(), left, done, "PREREQUISITE_BLOCKED",
                    "Waiting for prerequisite topic(s) " + blocking + (outsidePlan
                            ? " that are not completed and are not part of this plan."
                            : " that could not be fully scheduled in this period."));
        }
        if (activity.deadline() != null) {
            return new UnscheduledActivity(activity.key(), activity.title(), left, done, "DEADLINE_CONFLICT",
                    "Only " + done + " of " + (done + left) + " minute(s) fit in the available time before the deadline.");
        }
        return new UnscheduledActivity(activity.key(), activity.title(), left, done, "INSUFFICIENT_AVAILABILITY",
                "Not enough available study time in this period; " + left + " minute(s) remain.");
    }

    /** Consecutive chunks of the same activity become one session. */
    private static void appendOrMerge(List<PlannedSession> sessions, PlannedSession next) {
        if (!sessions.isEmpty()) {
            PlannedSession last = sessions.get(sessions.size() - 1);
            if (last.activity().equals(next.activity()) && last.end().equals(next.start())) {
                sessions.set(sessions.size() - 1, new PlannedSession(last.activity(), last.start(), next.end()));
                return;
            }
        }
        sessions.add(next);
    }

    /** preferredAfter[i] = preferred minutes in windows strictly after window i. */
    private static long[] suffixPreferredMinutes(List<TimeWindow> windows) {
        long[] result = new long[windows.size()];
        long sum = 0;
        for (int i = windows.size() - 1; i >= 0; i--) {
            result[i] = sum;
            if (windows.get(i).preferred()) sum += windows.get(i).minutes();
        }
        return result;
    }

    /** Titles by key, convenient for callers building responses. */
    public static Map<ActivityKey, String> titles(List<SchedulingActivity> activities) {
        Map<ActivityKey, String> titles = new LinkedHashMap<>();
        for (SchedulingActivity activity : activities) titles.put(activity.key(), activity.title());
        return titles;
    }
}
