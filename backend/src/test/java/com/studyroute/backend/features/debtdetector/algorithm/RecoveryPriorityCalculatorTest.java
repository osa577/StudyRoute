package com.studyroute.backend.features.debtdetector.algorithm;

import com.studyroute.backend.common.model.enums.CompletionStatus;
import com.studyroute.backend.features.debtdetector.model.AcademicTask;
import com.studyroute.backend.features.debtdetector.model.DebtAssessment;
import com.studyroute.backend.features.debtdetector.model.DebtReason;
import com.studyroute.backend.features.debtdetector.model.PriorityCategory;
import com.studyroute.backend.features.debtdetector.model.PrioritizedDebt;
import com.studyroute.backend.features.debtdetector.model.RecoveryPriority;
import com.studyroute.backend.features.debtdetector.model.TaskStatus;
import com.studyroute.backend.features.debtdetector.model.TaskType;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecoveryPriorityCalculatorTest {

    private static final Instant NOW =
            Instant.parse("2026-12-01T06:00:00Z");

    private static final double DELTA = 0.000001;

    private final RecoveryPriorityCalculator calculator =
            new RecoveryPriorityCalculator();

    private DebtAssessment debt(Integer confidence) {

        return new DebtAssessment(
                1L,
                1L,
                "Java Fundamentals",
                60,
                CompletionStatus.NOT_STARTED,
                confidence,
                List.of(DebtReason.INCOMPLETE_FOUNDATION),
                List.of(2L, 3L, 4L)
        );
    }

    private AcademicTask task(
            long id,
            long studentId,
            Long topicId,
            Instant deadline,
            int priority,
            TaskStatus status) {

        return new AcademicTask(
                id,
                studentId,
                1L,
                topicId,
                "Test task " + id,
                "Recovery priority test",
                TaskType.STUDY,
                deadline,
                priority,
                60,
                status,
                status == TaskStatus.COMPLETED
                        ? NOW : null,
                NOW,
                NOW
        );
    }

    @Test
    void shouldAssignMaximumUrgencyToOverdueTask() {

        assertEquals(
                1.0,
                calculator.calculateUrgency(
                        NOW.minus(1, ChronoUnit.DAYS),
                        NOW),
                DELTA
        );
    }

    @Test
    void shouldCalculateUrgencyForUpcomingDeadline() {

        assertEquals(
                0.5,
                calculator.calculateUrgency(
                        NOW.plus(7, ChronoUnit.DAYS),
                        NOW),
                DELTA
        );
    }

    @Test
    void shouldAssignZeroUrgencyBeyondHorizon() {

        assertEquals(
                0.0,
                calculator.calculateUrgency(
                        NOW.plus(20, ChronoUnit.DAYS),
                        NOW),
                DELTA
        );
    }

    @Test
    void shouldAssignZeroUrgencyWithoutDeadline() {

        assertEquals(
                0.0,
                calculator.calculateUrgency(null, NOW),
                DELTA
        );
    }

    @Test
    void shouldNormalizeTaskImportance() {

        assertEquals(1.0,
                calculator.calculateImportance(1), DELTA);

        assertEquals(0.75,
                calculator.calculateImportance(2), DELTA);

        assertEquals(0.5,
                calculator.calculateImportance(3), DELTA);

        assertEquals(0.25,
                calculator.calculateImportance(4), DELTA);

        assertEquals(0.0,
                calculator.calculateImportance(5), DELTA);
    }

    @Test
    void shouldRejectInvalidTaskPriority() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculateImportance(0));

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculateImportance(6));
    }

    @Test
    void shouldCalculateWeightedScore() {

        var tasks = List.of(
                task(1, 1, 2L,
                        NOW.plus(7, ChronoUnit.DAYS),
                        1, TaskStatus.PENDING)
        );

        var result = calculator.calculate(
                1, debt(40), tasks, 4, NOW);

        assertEquals(0.5,
                result.urgencyScore(), DELTA);

        assertEquals(1.0,
                result.importanceScore(), DELTA);

        assertEquals(1.0,
                result.impactScore(), DELTA);

        assertEquals(0.6,
                result.confidenceDeficit(), DELTA);

        assertEquals(0.765,
                result.weightedScore(), DELTA);

        assertEquals(235, result.priorityKey());

        assertEquals(
                PriorityCategory.CRITICAL,
                result.category());
    }

    @Test
    void shouldNormalizeUnknownConfidence() {

        var result = calculator.calculate(
                1, debt(null), List.of(), 4, NOW);

        assertNull(result.confidenceDeficit());

        assertEquals(
                0.375 / 0.85,
                result.weightedScore(),
                DELTA);

        assertEquals(559, result.priorityKey());
    }

    @Test
    void shouldUseNeutralImportanceWithoutTasks() {

        var result = calculator.calculate(
                1, debt(40), List.of(), 4, NOW);

        assertEquals(
                0.5, result.importanceScore(), DELTA);

        assertNull(result.earliestDeadline());
    }

    @Test
    void shouldSelectEarliestDeadlineAndHighestImportance() {

        Instant earlier =
                NOW.plus(2, ChronoUnit.DAYS);

        var tasks = List.of(
                task(1, 1, 2L,
                        NOW.plus(10, ChronoUnit.DAYS),
                        1, TaskStatus.PENDING),

                task(2, 1, 3L,
                        earlier,
                        3, TaskStatus.IN_PROGRESS)
        );

        var result = calculator.calculate(
                1, debt(40), tasks, 4, NOW);

        assertEquals(
                earlier, result.earliestDeadline());

        assertEquals(
                1.0, result.importanceScore(), DELTA);
    }

    @Test
    void shouldIgnoreCompletedAndCancelledTasks() {

        var tasks = List.of(
                task(1, 1, 2L, NOW,
                        1, TaskStatus.COMPLETED),

                task(2, 1, 3L, NOW,
                        1, TaskStatus.CANCELLED)
        );

        var result = calculator.calculate(
                1, debt(40), tasks, 4, NOW);

        assertEquals(
                0.0, result.urgencyScore(), DELTA);

        assertEquals(
                0.5, result.importanceScore(), DELTA);
    }

    @Test
    void shouldIgnoreUnrelatedAndOtherStudentTasks() {

        var tasks = List.of(
                task(1, 1, 99L, NOW,
                        1, TaskStatus.PENDING),

                task(2, 2, 2L, NOW,
                        1, TaskStatus.PENDING),

                task(3, 1, null, NOW,
                        1, TaskStatus.PENDING)
        );

        var result = calculator.calculate(
                1, debt(40), tasks, 4, NOW);

        assertEquals(
                0.0, result.urgencyScore(), DELTA);

        assertEquals(
                0.5, result.importanceScore(), DELTA);
    }

    @Test
    void shouldRejectInvalidImpactCount() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(
                        1, debt(40),
                        List.of(), 2, NOW));
    }

    @Test
    void shouldClassifyPriorityBoundaries() {

        assertEquals(PriorityCategory.CRITICAL,
                PriorityCategory.fromKey(0));

        assertEquals(PriorityCategory.CRITICAL,
                PriorityCategory.fromKey(249));

        assertEquals(PriorityCategory.HIGH,
                PriorityCategory.fromKey(250));

        assertEquals(PriorityCategory.HIGH,
                PriorityCategory.fromKey(499));

        assertEquals(PriorityCategory.MEDIUM,
                PriorityCategory.fromKey(500));

        assertEquals(PriorityCategory.MEDIUM,
                PriorityCategory.fromKey(749));

        assertEquals(PriorityCategory.LOW,
                PriorityCategory.fromKey(750));

        assertEquals(PriorityCategory.LOW,
                PriorityCategory.fromKey(1000));
    }

    @Test
    void shouldPreferLowerPriorityKey() {

        var high = new PrioritizedDebt(
                debt(40),
                new RecoveryPriority(
                        1, 1, 1, 0.6,
                        0.94, 60, NOW));

        var low = new PrioritizedDebt(
                debt(40),
                new RecoveryPriority(
                        0, 0.5, 1, 0.6,
                        0.465, 535, null));

        assertTrue(
                PrioritizedDebt.COMPARATOR.compare(
                        high, low) < 0);
    }

    @Test
    void shouldPreferEarlierDeadlineForEqualKeys() {

        var first = new PrioritizedDebt(
                debt(40),
                new RecoveryPriority(
                        0.5, 0.5, 1, 0.6,
                        0.64, 360, NOW));

        var second = new PrioritizedDebt(
                debt(40),
                new RecoveryPriority(
                        0.5, 0.5, 1, 0.6,
                        0.64, 360,
                        NOW.plus(1, ChronoUnit.DAYS)));

        assertTrue(
                PrioritizedDebt.COMPARATOR.compare(
                        first, second) < 0);
    }

    @Test
    void shouldPreferDatedActivityOverUndatedActivity() {

        var dated = new PrioritizedDebt(
                debt(40),
                new RecoveryPriority(
                        0, 0.5, 1, 0.6,
                        0.465, 535, NOW));

        var undated = new PrioritizedDebt(
                debt(40),
                new RecoveryPriority(
                        0, 0.5, 1, 0.6,
                        0.465, 535, null));

        assertTrue(
                PrioritizedDebt.COMPARATOR.compare(
                        dated, undated) < 0);
    }

    @Test
    void shouldUseTopicIdAsFinalTieBreaker() {

        var anotherDebt = new DebtAssessment(
                2L, 1L, "Arrays", 60,
                CompletionStatus.NOT_STARTED,
                40,
                List.of(DebtReason.INCOMPLETE_FOUNDATION),
                List.of(3L, 4L)
        );

        var priority = new RecoveryPriority(
                0, 0.5, 1, 0.6,
                0.465, 535, null);

        var first = new PrioritizedDebt(
                debt(40), priority);

        var second = new PrioritizedDebt(
                anotherDebt, priority);

        assertTrue(
                PrioritizedDebt.COMPARATOR.compare(
                        first, second) < 0);
    }

    @Test
    void shouldExtractHighestPriorityUsingCustomHeap() {

        var high = new PrioritizedDebt(
                debt(40),
                new RecoveryPriority(
                        1, 1, 1, 0.6,
                        0.94, 60, NOW));

        var low = new PrioritizedDebt(
                debt(40),
                new RecoveryPriority(
                        0, 0.5, 1, 0.6,
                        0.465, 535, null));

        var heap = new BinaryMinHeap<PrioritizedDebt>(
                PrioritizedDebt.COMPARATOR);

        heap.insert(low);
        heap.insert(high);

        assertEquals(high, heap.extractMin());
        assertEquals(low, heap.extractMin());
        assertTrue(heap.isEmpty());
    }
}