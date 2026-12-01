package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.util.List;

/** Output of one scheduling run: chronological sessions plus explicit unscheduled work and warnings. */
public record ScheduleResult(
        List<PlannedSession> sessions,
        List<UnscheduledActivity> unscheduledActivities,
        List<ScheduleWarning> warnings
) {
    public ScheduleResult {
        sessions = List.copyOf(sessions);
        unscheduledActivities = List.copyOf(unscheduledActivities);
        warnings = List.copyOf(warnings);
    }

    public long scheduledMinutes() {
        long total = 0;
        for (PlannedSession session : sessions) total += session.minutes();
        return total;
    }
}
