package com.studyroute.backend.features.debtdetector.model;

import java.time.Instant;

public record AcademicTask(
        long taskId,
        long studentId,
        long subjectId,
        Long topicId,
        String title,
        String description,
        TaskType taskType,
        Instant deadline,
        int priorityLevel,
        int estimatedMinutes,
        TaskStatus taskStatus,
        Instant completedAt,
        Instant createdAt,
        Instant updatedAt
) {

    public boolean isActive() {
        return taskStatus == TaskStatus.PENDING
                || taskStatus == TaskStatus.IN_PROGRESS;
    }

    public boolean isOverdue(Instant currentTime) {
        return isActive()
                && deadline != null
                && deadline.isBefore(currentTime);
    }
}