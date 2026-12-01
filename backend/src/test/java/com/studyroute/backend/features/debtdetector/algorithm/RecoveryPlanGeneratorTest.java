package com.studyroute.backend.features.debtdetector.algorithm;

import com.studyroute.backend.common.model.Topic;
import com.studyroute.backend.common.model.TopicPrerequisite;
import com.studyroute.backend.common.model.TopicProgress;
import com.studyroute.backend.common.model.enums.CompletionStatus;
import com.studyroute.backend.features.debtdetector.model.AcademicTask;
import com.studyroute.backend.features.debtdetector.model.RecoveryActivityType;
import com.studyroute.backend.features.debtdetector.model.TaskStatus;
import com.studyroute.backend.features.debtdetector.model.TaskType;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecoveryPlanGeneratorTest {

    private static final Instant NOW =
            Instant.parse("2026-12-01T06:00:00Z");

    private final RecoveryPlanGenerator generator =
            new RecoveryPlanGenerator(
                    new LearningDebtDetector(
                            new DependencyImpactAnalyzer()),
                    new RecoveryPriorityCalculator(),
                    new PrerequisiteEligibilityAnalyzer()
            );

    private Topic topic(long id) {

        return new Topic(
                id, 1L, 1L,
                "Topic " + id,
                "Test topic",
                60,
                NOW, NOW
        );
    }

    private TopicPrerequisite edge(long from, long to) {

        return new TopicPrerequisite(
                1L, from, to, NOW);
    }

    private TopicProgress completed(
            long topicId, Integer confidence) {

        return new TopicProgress(
                1L,
                topicId,
                CompletionStatus.COMPLETED,
                confidence,
                NOW,
                NOW
        );
    }

    @Test
    void shouldGenerateRecoveryForIncompleteFoundation() {

        var result = generator.generate(
                1,
                List.of(topic(1), topic(2)),
                List.of(edge(1, 2)),
                List.of(),
                List.of(),
                NOW
        );

        assertEquals(1, result.totalActivities());

        assertEquals(
                RecoveryActivityType.COMPLETE_TOPIC,
                result.activities().get(0).activityType());

        assertEquals(60, result.totalEstimatedMinutes());
        assertEquals(1, result.eligibleCount());
    }

    @Test
    void shouldGenerateRevisionForLowConfidence() {

        var result = generator.generate(
                1,
                List.of(topic(1), topic(2)),
                List.of(edge(1, 2)),
                List.of(completed(1, 40)),
                List.of(),
                NOW
        );

        assertEquals(1, result.totalActivities());

        assertEquals(
                RecoveryActivityType.REVISE_TOPIC,
                result.activities().get(0).activityType());

        assertEquals(30, result.totalEstimatedMinutes());
    }

    @Test
    void shouldReturnEmptyPlanWithoutDebt() {

        var result = generator.generate(
                1,
                List.of(topic(1), topic(2)),
                List.of(edge(1, 2)),
                List.of(completed(1, 90)),
                List.of(),
                NOW
        );

        assertEquals(0, result.totalActivities());
        assertEquals(0, result.totalEstimatedMinutes());
    }

    @Test
    void shouldIdentifyBlockedRecoveryActivities() {

        var result = generator.generate(
                1,
                List.of(topic(1), topic(2), topic(3)),
                List.of(edge(1, 2), edge(2, 3)),
                List.of(),
                List.of(),
                NOW
        );

        assertEquals(2, result.totalActivities());
        assertEquals(1, result.eligibleCount());
        assertEquals(1, result.blockedCount());

        assertEquals(
                1L,
                result.eligibleActivities().get(0).topicId());

        assertEquals(
                List.of(1L),
                result.blockedActivities()
                        .get(0).missingPrerequisiteIds());
    }

    @Test
    void shouldIdentifyIndirectMissingPrerequisites() {

        var result = generator.generate(
                1,
                List.of(
                        topic(1), topic(2),
                        topic(3), topic(4)),
                List.of(
                        edge(1, 2),
                        edge(2, 3),
                        edge(3, 4)),
                List.of(completed(2, 90)),
                List.of(),
                NOW
        );

        var activity = result.activities().stream()
                .filter(item -> item.topicId() == 3)
                .findFirst()
                .orElseThrow();

        assertFalse(activity.eligible());

        assertEquals(
                List.of(1L),
                activity.missingPrerequisiteIds());
    }

    @Test
    void shouldAllowActivityWhenPrerequisitesCompleted() {

        var result = generator.generate(
                1,
                List.of(topic(1), topic(2), topic(3)),
                List.of(edge(1, 2), edge(2, 3)),
                List.of(completed(1, 90)),
                List.of(),
                NOW
        );

        assertEquals(1, result.totalActivities());
        assertEquals(2L, result.activities().get(0).topicId());
        assertTrue(result.activities().get(0).eligible());
    }

    @Test
    void shouldRankActivitiesUsingMinHeap() {

        var result = generator.generate(
                1,
                List.of(topic(1), topic(2), topic(3)),
                List.of(edge(1, 2), edge(2, 3)),
                List.of(),
                List.of(),
                NOW
        );

        var activities = result.activities();

        assertEquals(2, activities.size());

        assertTrue(
                activities.get(0).priorityKey()
                <= activities.get(1).priorityKey());
    }

    @Test
    void shouldNotAllowPriorityToOverridePrerequisites() {

        var urgentTask = new AcademicTask(
                1L,
                1L,
                1L,
                2L,
                "Urgent study task",
                "Test",
                TaskType.STUDY,
                NOW,
                1,
                60,
                TaskStatus.PENDING,
                null,
                NOW,
                NOW
        );

        var incompleteFoundation = new TopicProgress(
                1L,
                1L,
                CompletionStatus.IN_PROGRESS,
                100,
                null,
                NOW
        );

        var result = generator.generate(
                1,
                List.of(topic(1), topic(2), topic(3)),
                List.of(edge(1, 2), edge(2, 3)),
                List.of(
                        incompleteFoundation,
                        completed(2, 0)
                ),
                List.of(urgentTask),
                NOW
        );

        assertEquals(2, result.totalActivities());

        var first = result.activities().get(0);
        var second = result.activities().get(1);

        assertEquals(2L, first.topicId());
        assertEquals(1L, second.topicId());

        assertTrue(
                first.priorityKey() < second.priorityKey());

        assertFalse(first.eligible());

        assertEquals(
                List.of(1L),
                first.missingPrerequisiteIds());

        assertTrue(second.eligible());

        assertEquals(
                1L,
                result.eligibleActivities().get(0).topicId());
    }

    @Test
    void shouldReturnEmptyPlanForEmptyData() {

        var result = generator.generate(
                1,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                NOW
        );

        assertTrue(result.activities().isEmpty());
    }

    @Test
    void shouldRejectInvalidStudentId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> generator.generate(
                        0,
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        NOW)
        );
    }

    @Test
    void shouldIgnoreOtherStudentPrerequisites() {

        var result = generator.generate(
                1,
                List.of(topic(1), topic(2)),
                List.of(
                        new TopicPrerequisite(
                                2L, 1L, 2L, NOW)),
                List.of(),
                List.of(),
                NOW
        );

        assertTrue(result.activities().isEmpty());
    }
    @Test
    void shouldCalculateTotalRecoveryDuration() {

        var result = generator.generate(
                1,
                List.of(topic(1), topic(2), topic(3)),
                List.of(edge(1, 2), edge(2, 3)),
                List.of(completed(1, 40)),
                List.of(),
                NOW
        );

        assertEquals(2, result.totalActivities());
        assertEquals(90, result.totalEstimatedMinutes());
    }
}