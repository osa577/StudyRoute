package com.studyroute.backend.common.model;

import com.studyroute.backend.common.model.enums.ScheduleStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/** A generated study schedule. The version changes whenever the schedule or its sessions change. */
public record StudySchedule(
        long scheduleId,
        long studentId,
        String scheduleName,
        LocalDate startDate,
        LocalDate endDate,
        ScheduleStatus scheduleStatus,
        int version,
        Instant generatedAt,
        Instant updatedAt
) {
    public StudySchedule {
        if (scheduleId <= 0 || studentId <= 0) {
            throw new IllegalArgumentException("Schedule and student IDs must be positive");
        }
        Objects.requireNonNull(scheduleName, "scheduleName");
        Objects.requireNonNull(startDate, "startDate");
        Objects.requireNonNull(endDate, "endDate");
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date must not precede start date");
        }
        Objects.requireNonNull(scheduleStatus, "scheduleStatus");
        if (version < 1) {
            throw new IllegalArgumentException("Version must be at least 1");
        }
        Objects.requireNonNull(generatedAt, "generatedAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
