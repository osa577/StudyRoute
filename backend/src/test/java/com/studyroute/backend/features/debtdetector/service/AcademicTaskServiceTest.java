package com.studyroute.backend.features.debtdetector.service;

import com.studyroute.backend.common.contract.SubjectReader;
import com.studyroute.backend.common.contract.TopicReader;
import com.studyroute.backend.common.model.Subject;
import com.studyroute.backend.common.model.Topic;
import com.studyroute.backend.features.debtdetector.dto.AcademicTaskDtos.TaskRequest;
import com.studyroute.backend.features.debtdetector.model.AcademicTask;
import com.studyroute.backend.features.debtdetector.model.TaskStatus;
import com.studyroute.backend.features.debtdetector.model.TaskType;
import com.studyroute.backend.features.debtdetector.repository.AcademicTaskRepository;
import com.studyroute.backend.features.debtdetector.algorithm.AcademicTaskPrioritizer;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AcademicTaskServiceTest {

    private AcademicTaskRepository repository;
    private SubjectReader subjectReader;
    private TopicReader topicReader;
    private AcademicTaskService service;

    @BeforeEach
    void setUp() {

        repository = mock(AcademicTaskRepository.class);
        subjectReader = mock(SubjectReader.class);
        topicReader = mock(TopicReader.class);

        service = new AcademicTaskService(
                repository,
                subjectReader,
                topicReader,
                new AcademicTaskPrioritizer()
        );

        when(subjectReader.findById(1L, 10L))
                .thenReturn(Optional.of(mock(Subject.class)));
    }

    private TaskRequest request(
            String title,
            TaskType type,
            Instant deadline,
            int priority,
            int minutes) {

        return new TaskRequest(
                10L,
                null,
                title,
                "Test description",
                type,
                deadline,
                priority,
                minutes
        );
    }

    private AcademicTask task() {

        return new AcademicTask(
                100L,
                1L,
                10L,
                null,
                "Java Revision",
                null,
                TaskType.REVISION,
                null,
                3,
                60,
                TaskStatus.PENDING,
                null,
                Instant.now(),
                Instant.now()
        );
    }

    @Test
    void rejectsBlankTitle() {

        assertThrows(
                DebtServiceException.class,
                () -> service.createTask(
                        1L,
                        request(" ", TaskType.STUDY,
                                null, 3, 60))
        );

        verifyNoInteractions(repository);
    }

    @Test
    void rejectsInvalidPriority() {

        assertThrows(
                DebtServiceException.class,
                () -> service.createTask(
                        1L,
                        request("Java", TaskType.STUDY,
                                null, 6, 60))
        );

        verifyNoInteractions(repository);
    }

    @Test
    void rejectsInvalidDuration() {

        assertThrows(
                DebtServiceException.class,
                () -> service.createTask(
                        1L,
                        request("Java", TaskType.STUDY,
                                null, 3, 0))
        );

        verifyNoInteractions(repository);
    }

    @Test
    void rejectsAssignmentWithoutDeadline() {

        assertThrows(
                DebtServiceException.class,
                () -> service.createTask(
                        1L,
                        request("Assignment", TaskType.ASSIGNMENT,
                                null, 3, 60))
        );

        verifyNoInteractions(repository);
    }

    @Test
    void rejectsExaminationWithoutDeadline() {

        assertThrows(
                DebtServiceException.class,
                () -> service.createTask(
                        1L,
                        request("Exam", TaskType.EXAMINATION,
                                null, 3, 60))
        );

        verifyNoInteractions(repository);
    }

    @Test
    void rejectsMissingOrUnauthorizedSubject() {

        when(subjectReader.findById(1L, 10L))
                .thenReturn(Optional.empty());

        assertThrows(
                DebtServiceException.class,
                () -> service.createTask(
                        1L,
                        request("Java", TaskType.STUDY,
                                null, 3, 60))
        );

        verifyNoInteractions(repository);
    }

    @Test
    void rejectsTopicFromAnotherSubject() {

        Topic topic = new Topic(
                20L, 1L, 99L,
                "Arrays", null, 60,
                Instant.now(), Instant.now()
        );

        when(topicReader.findById(1L, 20L))
                .thenReturn(Optional.of(topic));

        TaskRequest request = new TaskRequest(
                10L, 20L, "Arrays",
                null, TaskType.STUDY,
                null, 3, 60
        );

        assertThrows(
                DebtServiceException.class,
                () -> service.createTask(1L, request)
        );

        verifyNoInteractions(repository);
    }

    @Test
    void rejectsUnauthenticatedStudent() {

        var exception = assertThrows(
                DebtServiceException.class,
                () -> service.getTasks(0L, null, null)
        );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatus()
        );

        verifyNoInteractions(repository);
    }

    @Test
    void rejectsMissingTask() {

        when(repository.findById(1L, 999L))
                .thenReturn(Optional.empty());

        var exception = assertThrows(
                DebtServiceException.class,
                () -> service.getTask(1L, 999L)
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatus()
        );
    }

    @Test
    void retrievesStudentTasks() {

        when(repository.findAllByStudent(1L))
                .thenReturn(List.of(task()));

        assertEquals(
                1,
                service.getTasks(1L, null, null).size()
        );

        verify(repository).findAllByStudent(1L);
    }

    @Test
    void createsValidTask() {

        when(repository.insert(any(AcademicTask.class)))
                .thenReturn(100L);

        when(repository.findById(1L, 100L))
                .thenReturn(Optional.of(task()));

        AcademicTask result = service.createTask(
                1L,
                request("Java Revision", TaskType.REVISION,
                        null, 3, 60)
        );

        assertEquals(100L, result.taskId());

        verify(repository).insert(argThat(saved ->
                saved.studentId() == 1L
                && saved.taskStatus() == TaskStatus.PENDING
                && saved.estimatedMinutes() == 60
        ));
    }

    @Test
    void updatesTaskDetails() {

        AcademicTask original = task();

        when(repository.findById(1L, 100L))
                .thenReturn(Optional.of(original));

        service.updateTask(
                1L, 100L,
                request("Updated title", TaskType.REVISION,
                        null, 2, 90)
        );

        verify(repository).update(argThat(updated ->
                updated.title().equals("Updated title")
                && updated.priorityLevel() == 2
                && updated.estimatedMinutes() == 90
                && updated.taskStatus() == original.taskStatus()
        ));
    }

    @Test
    void updatesTaskStatus() {

        when(repository.findById(1L, 100L))
                .thenReturn(Optional.of(task()));

        service.updateStatus(
                1L, 100L, TaskStatus.COMPLETED);

        verify(repository).updateStatus(
                eq(1L),
                eq(100L),
                eq(TaskStatus.COMPLETED),
                any(Instant.class)
        );
    }

    @Test
    void handlesDeletionConflict() {

        when(repository.findById(1L, 100L))
                .thenReturn(Optional.of(task()));

        when(repository.delete(1L, 100L))
                .thenThrow(new DataIntegrityViolationException(
                        "Referenced task"));

        var exception = assertThrows(
                DebtServiceException.class,
                () -> service.deleteTask(1L, 100L)
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatus()
        );
    }

    @Test
    void rejectsInvalidUpcomingPeriod() {

        assertThrows(
                DebtServiceException.class,
                () -> service.getUpcomingTasks(1L, 0)
        );

        verifyNoInteractions(repository);
    }

    @Test
    void retrievesOverdueTasks() {

        when(repository.findOverdue(
                eq(1L), any(Instant.class)))
                .thenReturn(List.of());

        assertTrue(
                service.getOverdueTasks(1L).isEmpty()
        );

        verify(repository).findOverdue(
                eq(1L), any(Instant.class));
    }
}