package com.studyroute.backend.features.debtdetector.algorithm;

import com.studyroute.backend.features.debtdetector.model.AcademicTask;
import com.studyroute.backend.features.debtdetector.model.TaskStatus;
import com.studyroute.backend.features.debtdetector.model.TaskType;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AcademicTaskPrioritizerTest {

    private static final Instant NOW =
            Instant.parse("2026-11-30T08:00:00Z");

    private final AcademicTaskPrioritizer prioritizer =
            new AcademicTaskPrioritizer();

    private AcademicTask task(
            long id,
            Instant deadline,
            int priority,
            TaskStatus status) {

        return new AcademicTask(
                id,
                1L,
                10L,
                null,
                "Task " + id,
                null,
                TaskType.STUDY,
                deadline,
                priority,
                60,
                status,
                status == TaskStatus.COMPLETED ? NOW : null,
                NOW,
                NOW
        );
    }

    private List<Long> ids(List<AcademicTask> tasks) {

        return tasks.stream()
                .map(AcademicTask::taskId)
                .toList();
    }

    @Test
    void prioritizesOverdueTasksFirst() {

        AcademicTask upcoming = task(
                1L, NOW.plus(1, ChronoUnit.DAYS),
                1, TaskStatus.PENDING);

        AcademicTask overdue = task(
                2L, NOW.minus(1, ChronoUnit.DAYS),
                5, TaskStatus.PENDING);

        assertEquals(
                List.of(2L, 1L),
                ids(prioritizer.prioritize(
                        List.of(upcoming, overdue), NOW))
        );
    }

    @Test
    void prioritizesEarlierDeadlines() {

        AcademicTask later = task(
                1L, NOW.plus(5, ChronoUnit.DAYS),
                3, TaskStatus.PENDING);

        AcademicTask earlier = task(
                2L, NOW.plus(1, ChronoUnit.DAYS),
                3, TaskStatus.PENDING);

        assertEquals(
                List.of(2L, 1L),
                ids(prioritizer.prioritize(
                        List.of(later, earlier), NOW))
        );
    }

    @Test
    void usesImportanceForEqualDeadlines() {

        Instant deadline = NOW.plus(2, ChronoUnit.DAYS);

        AcademicTask low = task(
                1L, deadline, 5, TaskStatus.PENDING);

        AcademicTask high = task(
                2L, deadline, 1, TaskStatus.PENDING);

        assertEquals(
                List.of(2L, 1L),
                ids(prioritizer.prioritize(
                        List.of(low, high), NOW))
        );
    }

    @Test
    void putsUndatedTasksLast() {

        AcademicTask undated = task(
                1L, null, 1, TaskStatus.PENDING);

        AcademicTask dated = task(
                2L, NOW.plus(10, ChronoUnit.DAYS),
                5, TaskStatus.PENDING);

        assertEquals(
                List.of(2L, 1L),
                ids(prioritizer.prioritize(
                        List.of(undated, dated), NOW))
        );
    }

    @Test
    void excludesCompletedAndCancelledTasks() {

        AcademicTask completed = task(
                1L, NOW, 1, TaskStatus.COMPLETED);

        AcademicTask cancelled = task(
                2L, NOW, 1, TaskStatus.CANCELLED);

        AcademicTask pending = task(
                3L, NOW, 3, TaskStatus.PENDING);

        assertEquals(
                List.of(3L),
                ids(prioritizer.prioritize(
                        List.of(completed, cancelled, pending),
                        NOW))
        );
    }

    @Test
    void includesInProgressTasks() {

        AcademicTask inProgress = task(
                1L, NOW, 3, TaskStatus.IN_PROGRESS);

        assertEquals(
                List.of(1L),
                ids(prioritizer.prioritize(
                        List.of(inProgress), NOW))
        );
    }

    @Test
    void breaksEqualPrioritiesUsingTaskId() {

        AcademicTask second = task(
                2L, NOW, 3, TaskStatus.PENDING);

        AcademicTask first = task(
                1L, NOW, 3, TaskStatus.PENDING);

        assertEquals(
                List.of(1L, 2L),
                ids(prioritizer.prioritize(
                        List.of(second, first), NOW))
        );
    }

    @Test
    void handlesEmptyTaskList() {

        assertTrue(
                prioritizer.prioritize(
                        List.of(), NOW).isEmpty()
        );
    }

    @Test
    void prioritizesUndatedTasksByImportance() {

        AcademicTask low = task(
                1L, null, 5, TaskStatus.PENDING);

        AcademicTask high = task(
                2L, null, 1, TaskStatus.PENDING);

        assertEquals(
                List.of(2L, 1L),
                ids(prioritizer.prioritize(
                        List.of(low, high), NOW))
        );
    }

    @Test
    void handlesAllInactiveTasks() {

        AcademicTask completed = task(
                1L, NOW, 1, TaskStatus.COMPLETED);

        AcademicTask cancelled = task(
                2L, NOW, 1, TaskStatus.CANCELLED);

        assertTrue(
                prioritizer.prioritize(
                        List.of(completed, cancelled),
                        NOW).isEmpty()
        );
    }
}