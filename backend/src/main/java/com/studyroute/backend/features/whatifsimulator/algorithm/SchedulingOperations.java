package com.studyroute.backend.features.whatifsimulator.algorithm;

/** Agreed scheduling contract (algorithm-design.md section 38.3). Implementations never touch the database. */
public interface SchedulingOperations {

    ScheduleResult generateSchedule(SchedulingInput input);
}
