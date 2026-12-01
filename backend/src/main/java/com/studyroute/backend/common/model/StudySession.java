package com.studyroute.backend.common.model;

import com.studyroute.backend.common.model.enums.SessionStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** One scheduled study session. Exactly one academic activity reference is present. */
public record StudySession(
        long sessionId,
        long studentId,
        long scheduleId,
        Long topicId,
        Long taskId,
        Long recoveryItemId,
        Instant startsAt,
        Instant endsAt,
        SessionStatus sessionStatus,
        Instant completedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public StudySession {
        if (sessionId <= 0 || studentId <= 0 || scheduleId <= 0) {
            throw new IllegalArgumentException("Session, student and schedule IDs must be positive");
        }
        int references = (topicId == null ? 0 : 1) + (taskId == null ? 0 : 1) + (recoveryItemId == null ? 0 : 1);
        if (references != 1) {
            throw new IllegalArgumentException("A session must reference exactly one activity");
        }
        Objects.requireNonNull(startsAt, "startsAt");
        Objects.requireNonNull(endsAt, "endsAt");
        if (!startsAt.isBefore(endsAt)) {
            throw new IllegalArgumentException("Session must end after it starts");
        }
        Objects.requireNonNull(sessionStatus, "sessionStatus");
        if ((sessionStatus == SessionStatus.COMPLETED) != (completedAt != null)) {
            throw new IllegalArgumentException("Only completed sessions have a completion timestamp");
        }
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public long durationMinutes() {
        return Duration.between(startsAt, endsAt).toMinutes();
    }
}
