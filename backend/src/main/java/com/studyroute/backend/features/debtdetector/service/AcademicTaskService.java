package com.studyroute.backend.features.debtdetector.service;

import com.studyroute.backend.common.contract.SubjectReader;
import com.studyroute.backend.common.contract.TopicReader;
import com.studyroute.backend.features.debtdetector.dto.AcademicTaskDtos.TaskRequest;
import com.studyroute.backend.features.debtdetector.model.AcademicTask;
import com.studyroute.backend.features.debtdetector.model.TaskStatus;
import com.studyroute.backend.features.debtdetector.model.TaskType;
import com.studyroute.backend.features.debtdetector.repository.AcademicTaskRepository;
import com.studyroute.backend.features.debtdetector.algorithm.AcademicTaskPrioritizer;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
public class AcademicTaskService {

    private final AcademicTaskRepository repository;
    private final SubjectReader subjectReader;
    private final TopicReader topicReader;
    private final AcademicTaskPrioritizer taskPrioritizer;

    public AcademicTaskService(
        AcademicTaskRepository repository,
        SubjectReader subjectReader,
        TopicReader topicReader,
        AcademicTaskPrioritizer taskPrioritizer) {

    this.repository = repository;
    this.subjectReader = subjectReader;
    this.topicReader = topicReader;
    this.taskPrioritizer = taskPrioritizer;
}

    @Transactional(readOnly = true)
    public List<AcademicTask> getTasks(
            long studentId,
            Long subjectId,
            TaskStatus status) {

        validateStudent(studentId);

        if (subjectId != null) {
            validateSubject(studentId, subjectId);
        }

        return repository.findAllByStudent(studentId)
                .stream()
                .filter(task -> subjectId == null
                        || task.subjectId() == subjectId)
                .filter(task -> status == null
                        || task.taskStatus() == status)
                .toList();
    }

    @Transactional(readOnly = true)
    public AcademicTask getTask(long studentId, long taskId) {

        validateStudent(studentId);

        return repository.findById(studentId, taskId)
                .orElseThrow(() -> new DebtServiceException(
                        "TASK_NOT_FOUND",
                        "Academic task not found",
                        HttpStatus.NOT_FOUND
                ));
    }

    @Transactional
    public AcademicTask createTask(
            long studentId,
            TaskRequest request) {

        validateStudent(studentId);
        validateRequest(studentId, request);

        Instant now = Instant.now().truncatedTo(
                ChronoUnit.SECONDS);

        AcademicTask task = new AcademicTask(
                0L,
                studentId,
                request.subjectId(),
                request.topicId(),
                request.title().strip(),
                normalizeDescription(request.description()),
                request.taskType(),
                request.deadline(),
                request.priorityLevel(),
                request.estimatedMinutes(),
                TaskStatus.PENDING,
                null,
                now,
                now
        );

        long taskId = repository.insert(task);

        return getTask(studentId, taskId);
    }

    @Transactional
    public AcademicTask updateTask(
            long studentId,
            long taskId,
            TaskRequest request) {

        AcademicTask existing = getTask(studentId, taskId);

        validateRequest(studentId, request);

        AcademicTask updated = new AcademicTask(
                existing.taskId(),
                studentId,
                request.subjectId(),
                request.topicId(),
                request.title().strip(),
                normalizeDescription(request.description()),
                request.taskType(),
                request.deadline(),
                request.priorityLevel(),
                request.estimatedMinutes(),
                existing.taskStatus(),
                existing.completedAt(),
                existing.createdAt(),
                Instant.now().truncatedTo(ChronoUnit.SECONDS)
        );

        repository.update(updated);

        return getTask(studentId, taskId);
    }

    @Transactional
    public AcademicTask updateStatus(
            long studentId,
            long taskId,
            TaskStatus status) {

        getTask(studentId, taskId);

        if (status == null) {
            throw invalid("Task status is required");
        }

        repository.updateStatus(
                studentId,
                taskId,
                status,
                Instant.now().truncatedTo(ChronoUnit.SECONDS)
        );

        return getTask(studentId, taskId);
    }

    @Transactional
    public void deleteTask(long studentId, long taskId) {

        getTask(studentId, taskId);

        try {
            repository.delete(studentId, taskId);

        } catch (DataIntegrityViolationException exception) {

            throw new DebtServiceException(
                    "TASK_DELETE_CONFLICT",
                    "This task cannot be deleted because "
                    + "other records depend on it",
                    HttpStatus.CONFLICT
            );
        }
    }

    @Transactional(readOnly = true)
    public List<AcademicTask> getOverdueTasks(long studentId) {

        validateStudent(studentId);

        return repository.findOverdue(
                studentId,
                Instant.now()
        );
    }

    @Transactional(readOnly = true)
    public List<AcademicTask> getUpcomingTasks(
            long studentId,
            int days) {

        validateStudent(studentId);

        if (days < 1 || days > 365) {
            throw invalid(
                    "Upcoming period must be between 1 and 365 days");
        }

        Instant now = Instant.now();

        return repository.findUpcoming(
                studentId,
                now,
                now.plus(days, ChronoUnit.DAYS)
        );
    }
    
    @Transactional(readOnly = true)
    public List<AcademicTask> getPrioritizedTasks(long studentId) {

    validateStudent(studentId);

    List<AcademicTask> tasks =
            repository.findAllByStudent(studentId);

    return taskPrioritizer.prioritize(
            tasks,
            Instant.now()
    );
}

    private void validateRequest(
            long studentId,
            TaskRequest request) {

        if (request == null) {
            throw invalid("Task information is required");
        }

        if (request.subjectId() == null
                || request.subjectId() <= 0) {

            throw invalid("A valid subject is required");
        }

        validateSubject(studentId, request.subjectId());

        if (request.topicId() != null) {

            if (request.topicId() <= 0) {
                throw invalid("Invalid topic identifier");
            }

            var topic = topicReader.findById(
                    studentId,
                    request.topicId()
            ).orElseThrow(() ->
                    invalid("Selected topic was not found"));

            if (topic.subjectId() != request.subjectId()
                    || topic.studentId() != studentId) {

                throw invalid(
                        "Selected topic does not belong "
                        + "to the selected subject");
            }
        }

        if (request.title() == null
                || request.title().isBlank()) {

            throw invalid("Task title is required");
        }

        String title = request.title().strip();

        if (title.codePointCount(0, title.length()) > 200) {
            throw invalid(
                    "Task title must not exceed 200 characters");
        }

        if (request.description() != null
                && request.description()
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8)
                        .length > 65535) {

            throw invalid("Task description is too long");
        }

        if (request.taskType() == null) {
            throw invalid("Task type is required");
        }

        if (request.priorityLevel() == null
                || request.priorityLevel() < 1
                || request.priorityLevel() > 5) {

            throw invalid(
                    "Priority level must be between 1 and 5");
        }

        if (request.estimatedMinutes() == null
                || request.estimatedMinutes() <= 0) {

            throw invalid(
                    "Estimated duration must be positive");
        }

        boolean deadlineRequired =
                request.taskType() == TaskType.ASSIGNMENT
                || request.taskType() == TaskType.EXAMINATION;

        if (deadlineRequired && request.deadline() == null) {

            throw invalid(
                    "Assignments and examinations "
                    + "require a deadline");
        }
    }

    private void validateSubject(
            long studentId,
            long subjectId) {

        if (subjectId <= 0
                || subjectReader.findById(
                        studentId, subjectId).isEmpty()) {

            throw invalid("Selected subject was not found");
        }
    }

    private void validateStudent(long studentId) {

        if (studentId <= 0) {

            throw new DebtServiceException(
                    "AUTHENTICATION_REQUIRED",
                    "Authentication required",
                    HttpStatus.UNAUTHORIZED
            );
        }
    }

    private String normalizeDescription(String description) {

        if (description == null || description.isBlank()) {
            return null;
        }

        return description.strip();
    }

    private DebtServiceException invalid(String message) {

        return new DebtServiceException(
                "VALIDATION_ERROR",
                message,
                HttpStatus.BAD_REQUEST
        );
    }
}