package com.studyroute.backend.common.model.enums;

/** Study session lifecycle. Only PLANNED sessions may change state. */
public enum SessionStatus {
    PLANNED,
    COMPLETED,
    MISSED,
    CANCELLED
}
