package com.studyroute.backend.features.debtdetector.algorithm;

import com.studyroute.backend.common.model.Topic;
import com.studyroute.backend.common.model.TopicPrerequisite;
import com.studyroute.backend.common.model.TopicProgress;
import com.studyroute.backend.common.model.enums.CompletionStatus;
import com.studyroute.backend.features.debtdetector.model.DebtReason;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LearningDebtDetectorTest {

    private static final Instant NOW =
            Instant.parse("2026-11-30T10:00:00Z");

    private final LearningDebtDetector detector =
            new LearningDebtDetector(
                    new DependencyImpactAnalyzer());

    private Topic topic(long id) {
        return new Topic(
                id,
                1L,
                1L,
                "Topic " + id,
                "Test topic",
                60,
                NOW,
                NOW
        );
    }

    private TopicPrerequisite edge(long from, long to) {
        return new TopicPrerequisite(
                1L, from, to, NOW);
    }

    private TopicProgress progress(
            long topicId,
            CompletionStatus status,
            Integer confidence) {

        return new TopicProgress(
                1L,
                topicId,
                status,
                confidence,
                status == CompletionStatus.COMPLETED
                        ? NOW : null,
                NOW
        );
    }

    @Test
    void shouldDetectIncompleteFoundation() {

        var results = detector.detect(
                1,
                List.of(topic(1), topic(2)),
                List.of(edge(1, 2)),
                List.of(progress(
                        1,
                        CompletionStatus.IN_PROGRESS,
                        80))
        );

        assertEquals(1, results.size());

        assertTrue(results.get(0)
                .requiresCompletion());

        assertFalse(results.get(0)
                .requiresRevision());
    }

    @Test
    void shouldDetectLowConfidenceFoundation() {

        var results = detector.detect(
                1,
                List.of(topic(1), topic(2)),
                List.of(edge(1, 2)),
                List.of(progress(
                        1,
                        CompletionStatus.COMPLETED,
                        40))
        );

        assertEquals(1, results.size());

        assertTrue(results.get(0)
                .requiresRevision());

        assertFalse(results.get(0)
                .requiresCompletion());
    }

    @Test
    void shouldDetectBothDebtReasons() {

        var results = detector.detect(
                1,
                List.of(topic(1), topic(2)),
                List.of(edge(1, 2)),
                List.of(progress(
                        1,
                        CompletionStatus.IN_PROGRESS,
                        30))
        );

        assertEquals(
                List.of(
                        DebtReason.INCOMPLETE_FOUNDATION,
                        DebtReason.LOW_CONFIDENCE),
                results.get(0).reasons()
        );
    }

    @Test
    void shouldIgnoreCompletedHighConfidenceTopic() {

        var results = detector.detect(
                1,
                List.of(topic(1), topic(2)),
                List.of(edge(1, 2)),
                List.of(progress(
                        1,
                        CompletionStatus.COMPLETED,
                        90))
        );

        assertTrue(results.isEmpty());
    }

    @Test
    void shouldIgnoreCompletedUnknownConfidenceTopic() {

        var results = detector.detect(
                1,
                List.of(topic(1), topic(2)),
                List.of(edge(1, 2)),
                List.of(progress(
                        1,
                        CompletionStatus.COMPLETED,
                        null))
        );

        assertTrue(results.isEmpty());
    }

    @Test
    void shouldTreatMissingProgressAsNotStarted() {

        var results = detector.detect(
                1,
                List.of(topic(1), topic(2)),
                List.of(edge(1, 2)),
                List.of()
        );

        assertEquals(1, results.size());

        assertEquals(
                CompletionStatus.NOT_STARTED,
                results.get(0).completionStatus()
        );

        assertNull(results.get(0).confidenceLevel());

        assertEquals(
                List.of(DebtReason.INCOMPLETE_FOUNDATION),
                results.get(0).reasons()
        );
    }

    @Test
    void shouldIgnoreIsolatedTopics() {

        var results = detector.detect(
                1,
                List.of(topic(1)),
                List.of(),
                List.of()
        );

        assertTrue(results.isEmpty());
    }

    @Test
    void shouldNotDetectConfidenceAtThreshold() {

        var results = detector.detect(
                1,
                List.of(topic(1), topic(2)),
                List.of(edge(1, 2)),
                List.of(progress(
                        1,
                        CompletionStatus.COMPLETED,
                        60))
        );

        assertTrue(results.isEmpty());
    }

    @Test
    void shouldDetectConfidenceBelowThreshold() {

        var results = detector.detect(
                1,
                List.of(topic(1), topic(2)),
                List.of(edge(1, 2)),
                List.of(progress(
                        1,
                        CompletionStatus.COMPLETED,
                        59))
        );

        assertEquals(1, results.size());

        assertTrue(results.get(0)
                .requiresRevision());
    }

    @Test
    void shouldCalculateUniqueDependencyImpact() {

        var results = detector.detect(
                1,
                List.of(
                        topic(1),
                        topic(2),
                        topic(3),
                        topic(4)),
                List.of(
                        edge(1, 2),
                        edge(1, 3),
                        edge(2, 4),
                        edge(3, 4)),
                List.of()
        );

        var assessment = results.stream()
                .filter(debt -> debt.topicId() == 1)
                .findFirst()
                .orElseThrow();

        assertEquals(3, assessment.impactCount());

        assertEquals(
                List.of(2L, 3L, 4L),
                assessment.affectedTopicIds()
        );
    }

    @Test
    void shouldIgnoreOtherStudentEdges() {

        var results = detector.detect(
                1,
                List.of(topic(1), topic(2)),
                List.of(new TopicPrerequisite(
                        2L, 1L, 2L, NOW)),
                List.of()
        );

        assertTrue(results.isEmpty());
    }

    @Test
    void shouldIgnoreEdgesToUnknownTopics() {

        var results = detector.detect(
                1,
                List.of(topic(1)),
                List.of(edge(1, 999)),
                List.of()
        );

        assertTrue(results.isEmpty());
    }

    @Test
    void shouldReturnEmptyResultForEmptyTopics() {

        assertTrue(detector.detect(
                1,
                List.of(),
                List.of(),
                List.of()
        ).isEmpty());
    }

    @Test
    void shouldRejectInvalidStudentId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> detector.detect(
                        0,
                        List.of(),
                        List.of(),
                        List.of())
        );
    }

    @Test
    void shouldIgnoreOtherStudentProgress() {

        var results = detector.detect(
                1,
                List.of(topic(1), topic(2)),
                List.of(edge(1, 2)),
                List.of(new TopicProgress(
                        2L,
                        1L,
                        CompletionStatus.COMPLETED,
                        100,
                        NOW,
                        NOW))
        );

        assertEquals(1, results.size());

        assertEquals(
                CompletionStatus.NOT_STARTED,
                results.get(0).completionStatus()
        );
    }
}