package com.studyroute.backend.features.debtdetector.dto;

import com.studyroute.backend.features.debtdetector.model.AcademicTask;
import com.studyroute.backend.features.debtdetector.model.TaskType;
import com.studyroute.backend.features.debtdetector.model.TaskStatus;
import java.time.Instant;

public final class AcademicTaskDtos {

    private AcademicTaskDtos() {
    }

    public record TaskRequest(
            Long subjectId,
            Long topicId,
            String title,
            String description,
            TaskType taskType,
            Instant deadline,
            Integer priorityLevel,
            Integer estimatedMinutes
    ) {
    }

    public record StatusRequest(
            TaskStatus taskStatus
    ) {
    }

    public record TaskResponse(
            long taskId,
            long subjectId,
            Long topicId,
            String title,
            String description,
            TaskType taskType,
            Instant deadline,
            int priorityLevel,
            int estimatedMinutes,
            TaskStatus taskStatus,
            Instant completedAt
    ) {

        public static TaskResponse from(AcademicTask task) {

            return new TaskResponse(
                    task.taskId(),
                    task.subjectId(),
                    task.topicId(),
                    task.title(),
                    task.description(),
                    task.taskType(),
                    task.deadline(),
                    task.priorityLevel(),
                    task.estimatedMinutes(),
                    task.taskStatus(),
                    task.completedAt()
            );
        }
    }
}