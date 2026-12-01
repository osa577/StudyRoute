package com.studyroute.backend.common.model.enums;

/** Study schedule lifecycle. Only one ACTIVE schedule is permitted per student. */
public enum ScheduleStatus {
    DRAFT,
    ACTIVE,
    ARCHIVED
}
