package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Independent check of the hard constraints (algorithm-design.md section 26). Used after generation,
 * before activation and before accepting a simulation, so a schedule is never stored unvalidated.
 * Returns human-readable violations; an empty list means the schedule is valid.
 *
 * O(S log S + S x W + S x P) for S sessions, W windows, P prerequisite references.
 */
public final class ScheduleValidator {
    private ScheduleValidator() {}

    public static List<String> validate(List<PlannedSession> sessions, SchedulingInput input) {
        List<String> violations = new ArrayList<>();
        Map<ActivityKey, SchedulingActivity> activities = new HashMap<>();
        Map<Long, SchedulingActivity> topicActivities = new HashMap<>();
        for (SchedulingActivity activity : input.activities()) {
            activities.put(activity.key(), activity);
            if (activity.key().type() == ActivityType.TOPIC) topicActivities.put(activity.topicId(), activity);
        }

        List<PlannedSession> sorted = new ArrayList<>(sessions);
        sorted.sort(Comparator.comparing(PlannedSession::start));
        Map<ActivityKey, Long> minutes = new HashMap<>();
        Map<ActivityKey, PlannedSession> lastSession = new HashMap<>();

        for (int i = 0; i < sorted.size(); i++) {
            PlannedSession session = sorted.get(i);
            SchedulingActivity activity = activities.get(session.activity());
            if (activity == null) {
                violations.add("Session " + session.start() + " references an unknown or finished activity " + session.activity());
                continue;
            }
            if (i > 0 && session.start().isBefore(sorted.get(i - 1).end())) {
                violations.add("Sessions overlap at " + session.start());
            }
            boolean inside = false;
            for (TimeWindow window : input.windows()) {
                if (window.contains(session.start(), session.end())) { inside = true; break; }
            }
            if (!inside) violations.add("Session for \"" + activity.title() + "\" at " + session.start() + " is outside available study time");
            if (activity.deadline() != null && session.end().isAfter(activity.deadline())) {
                violations.add("Session for \"" + activity.title() + "\" ends after its deadline");
            }
            minutes.merge(session.activity(), session.minutes(), Long::sum);
            lastSession.put(session.activity(), session);
        }

        for (Map.Entry<ActivityKey, Long> entry : minutes.entrySet()) {
            SchedulingActivity activity = activities.get(entry.getKey());
            if (entry.getValue() > activity.remainingMinutes()) {
                violations.add("\"" + activity.title() + "\" is scheduled for more time than it still needs");
            }
        }

        // Prerequisite order: every prerequisite must be completed, or fully scheduled to finish first.
        for (PlannedSession session : sorted) {
            SchedulingActivity activity = activities.get(session.activity());
            if (activity == null) continue;
            for (Long prerequisite : activity.prerequisiteTopicIds()) {
                if (input.satisfiedTopicIds().contains(prerequisite)) continue;
                SchedulingActivity required = topicActivities.get(prerequisite);
                if (required != null && required.remainingMinutes() == 0) continue;
                long planned = required == null ? 0 : minutes.getOrDefault(required.key(), 0L);
                PlannedSession last = required == null ? null : lastSession.get(required.key());
                if (required == null || planned < required.remainingMinutes() || last == null
                        || last.end().isAfter(session.start())) {
                    violations.add("\"" + activity.title() + "\" at " + session.start()
                            + " starts before prerequisite topic " + prerequisite + " is completed");
                    break;
                }
            }
        }
        return violations;
    }
}
