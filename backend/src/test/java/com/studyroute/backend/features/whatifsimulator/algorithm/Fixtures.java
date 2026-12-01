package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

/** Small, readable fictional fixtures for algorithm tests. All times are UTC on 2026-12-01. */
final class Fixtures {
    static final ZoneId UTC = ZoneOffset.UTC;
    static final LocalDate DAY = LocalDate.of(2026, 12, 1);

    private Fixtures() {}

    static Instant at(String hhmm) {
        return Instant.parse("2026-12-01T" + hhmm + ":00Z");
    }

    static Instant at(int dayOffset, String hhmm) {
        return Instant.parse(DAY.plusDays(dayOffset) + "T" + hhmm + ":00Z");
    }

    static TimeWindow window(String from, String to, boolean preferred) {
        return new TimeWindow(at(from), at(to), preferred);
    }

    static SchedulingActivity topic(long id, int minutes, Long... prerequisites) {
        return new SchedulingActivity(ActivityKey.topic(id), "Topic " + id, id, minutes, null,
                ActivityPriority.topicBase(0), Set.of(prerequisites));
    }

    static SchedulingActivity task(long id, int minutes, int priorityLevel, Instant deadline, Long topicId,
                                   Long... prerequisites) {
        return new SchedulingActivity(ActivityKey.task(id), "Task " + id, topicId, minutes, deadline,
                ActivityPriority.taskBase(priorityLevel), Set.of(prerequisites));
    }

    static SchedulingInput input(List<TimeWindow> windows, List<SchedulingActivity> activities, Set<Long> satisfied) {
        return new SchedulingInput(windows, activities, satisfied, at(6, "23:59"), SchedulingInput.DEFAULT_MIN_SESSION_MINUTES);
    }
}
