package com.studyroute.backend.common.service;

import com.studyroute.backend.common.model.TopicProgress;
import com.studyroute.backend.common.model.enums.CompletionStatus;
import com.studyroute.backend.common.repository.TopicProgressRepository;
import com.studyroute.backend.common.repository.TopicProgressRepository.ProgressCounts;
import com.studyroute.backend.common.service.ProgressService.ProgressPatch;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import static com.studyroute.backend.common.model.enums.CompletionStatus.*;
import static org.junit.jupiter.api.Assertions.*;

/** Business-logic tests only. No Spring context or database is started. */
class ProgressServiceTest {
    private static final long A = 1, B = 2, TOPIC = 10, DEPENDENT = 11, FOREIGN = 20;
    private static final Instant PAST = Instant.parse("2025-01-01T00:00:00Z");
    private FakeProgress repo;
    private ProgressService service;

    @BeforeEach void setup() {
        repo = new FakeProgress();
        service = new ProgressService(repo);
    }

    private static ProgressPatch status(CompletionStatus value) {
        return new ProgressPatch(true, value, false, null);
    }
    private static ProgressPatch confidence(Integer value) {
        return new ProgressPatch(false, null, true, value);
    }
    private static void error(String code, Executable action) {
        assertEquals(code, assertThrows(ProgressServiceException.class, action).getCode());
    }
    private void seed(long student, long topic, CompletionStatus status, Integer confidence) {
        repo.rows.put(topic, new TopicProgress(student, topic, status, confidence,
                status == COMPLETED ? PAST : null, PAST));
    }

    @Test void missingProgressDefaultsToNotStarted() {
        var view = service.getTopicProgress(A, TOPIC);
        assertEquals(TOPIC, view.topicId());
        assertEquals(NOT_STARTED, view.completionStatus());
        assertNull(view.confidenceLevel());
        assertNull(view.completedAt());
        assertTrue(repo.rows.isEmpty());
    }
    @Test void existingProgressIsReturned() {
        seed(A, TOPIC, COMPLETED, 80);
        var view = service.getTopicProgress(A, TOPIC);
        assertEquals(COMPLETED, view.completionStatus());
        assertEquals(Integer.valueOf(80), view.confidenceLevel());
        assertEquals(PAST, view.completedAt());
    }
    @Test void foreignAndMissingTopicsCannotBeRead() {
        error("RESOURCE_NOT_FOUND", () -> service.getTopicProgress(A, FOREIGN));
        error("RESOURCE_NOT_FOUND", () -> service.getTopicProgress(A, 999));
    }
    @Test void foreignAndMissingTopicsCannotBeUpdated() {
        seed(B, FOREIGN, IN_PROGRESS, 50);
        var before = repo.rows.get(FOREIGN);
        error("RESOURCE_NOT_FOUND", () -> service.updateTopicProgress(A, FOREIGN, status(COMPLETED)));
        error("RESOURCE_NOT_FOUND", () -> service.updateTopicProgress(A, 999, status(COMPLETED)));
        assertEquals(before, repo.rows.get(FOREIGN));
        assertEquals(0, repo.writes);
    }
    @Test void unknownStudentCannotWrite() {
        error("RESOURCE_NOT_FOUND", () -> service.updateTopicProgress(99, TOPIC, status(COMPLETED)));
        assertEquals(List.of("student:99"), repo.locks);
        assertEquals(0, repo.writes);
    }
    @Test void unsafeIdentifiersRejected() {
        error("VALIDATION_ERROR", () -> service.getTopicProgress(0, TOPIC));
        error("VALIDATION_ERROR", () -> service.getTopicProgress(A, -1));
        error("VALIDATION_ERROR", () -> service.updateTopicProgress(A, 9_007_199_254_740_992L, status(COMPLETED)));
        error("VALIDATION_ERROR", () -> service.getOverallProgress(Long.MAX_VALUE));
        error("VALIDATION_ERROR", () -> service.getSubjectProgress(A, 0));
        assertEquals(0, repo.writes);
    }
    @Test void nullPatchAndExplicitNullStatusRejected() {
        error("VALIDATION_ERROR", () -> service.updateTopicProgress(A, TOPIC, null));
        error("VALIDATION_ERROR", () -> service.updateTopicProgress(A, TOPIC, status(null)));
        assertEquals(0, repo.writes);
    }
    @Test void confidenceOutsideRangeRejected() {
        error("VALIDATION_ERROR", () -> service.updateTopicProgress(A, TOPIC, confidence(-1)));
        error("VALIDATION_ERROR", () -> service.updateTopicProgress(A, TOPIC, confidence(101)));
        assertEquals(0, repo.writes);
    }
    @Test void confidenceBoundariesAccepted() {
        assertEquals(Integer.valueOf(0), service.updateTopicProgress(A, TOPIC, confidence(0)).confidenceLevel());
        assertEquals(Integer.valueOf(100), service.updateTopicProgress(A, TOPIC, confidence(100)).confidenceLevel());
        assertEquals(NOT_STARTED, repo.rows.get(TOPIC).completionStatus());
    }
    @Test void explicitNullConfidenceClearsValue() {
        seed(A, TOPIC, IN_PROGRESS, 70);
        var view = service.updateTopicProgress(A, TOPIC, confidence(null));
        assertNull(view.confidenceLevel());
        assertEquals(IN_PROGRESS, view.completionStatus());
    }
    @Test void statusOnlyPatchPreservesConfidence() {
        seed(A, TOPIC, NOT_STARTED, 25);
        var view = service.updateTopicProgress(A, TOPIC, status(IN_PROGRESS));
        assertEquals(IN_PROGRESS, view.completionStatus());
        assertEquals(Integer.valueOf(25), view.confidenceLevel());
        assertNull(view.completedAt());
    }
    @Test void completingTopicCreatesTimestamp() {
        var view = service.updateTopicProgress(A, TOPIC, new ProgressPatch(true, COMPLETED, true, 90));
        assertEquals(COMPLETED, view.completionStatus());
        assertEquals(Integer.valueOf(90), view.confidenceLevel());
        assertNotNull(view.completedAt());
        assertEquals(repo.rows.get(TOPIC).updatedAt(), view.completedAt());
    }
    @Test void confidenceEditPreservesCompletionTimestamp() {
        seed(A, TOPIC, COMPLETED, 80);
        var view = service.updateTopicProgress(A, TOPIC, confidence(95));
        assertEquals(PAST, view.completedAt());
        assertEquals(Integer.valueOf(95), view.confidenceLevel());
    }
    @Test void reopeningDoesNotEraseDependentCompletion() {
        seed(A, TOPIC, COMPLETED, 80);
        seed(A, DEPENDENT, COMPLETED, 90);
        var dependentBefore = repo.rows.get(DEPENDENT);
        var view = service.updateTopicProgress(A, TOPIC, status(IN_PROGRESS));
        assertEquals(IN_PROGRESS, view.completionStatus());
        assertNull(view.completedAt());
        assertEquals(dependentBefore, repo.rows.get(DEPENDENT));
    }
    @Test void noOpDoesNotWriteOrChangeTimestamp() {
        seed(A, TOPIC, COMPLETED, 80);
        var before = repo.rows.get(TOPIC);
        service.updateTopicProgress(A, TOPIC, new ProgressPatch(true, COMPLETED, true, 80));
        service.updateTopicProgress(A, TOPIC, new ProgressPatch(false, null, false, null));
        assertEquals(before, repo.rows.get(TOPIC));
        assertEquals(0, repo.writes);
    }
    @Test void defaultPatchDoesNotCreateRow() {
        service.updateTopicProgress(A, TOPIC, new ProgressPatch(true, NOT_STARTED, true, null));
        assertTrue(repo.rows.isEmpty());
        assertEquals(0, repo.writes);
    }
    @Test void updateRequestsStudentLockBeforeTopicLockAndWrite() {
        service.updateTopicProgress(A, TOPIC, status(IN_PROGRESS));
        assertEquals(List.of("student:1", "topic:1:10", "save:1:10"), repo.locks);
    }
    @Test void subjectSummaryIncludesNotStartedAndRoundsPercentage() {
        repo.subjectCounts = Optional.of(new ProgressCounts(1, 3, 2, 0));
        var view = service.getSubjectProgress(A, 100);
        assertEquals(100L, view.subjectId());
        assertEquals(3L, view.totalTopics());
        assertEquals(2L, view.completedTopics());
        assertEquals(0L, view.inProgressTopics());
        assertEquals(1L, view.notStartedTopics());
        assertEquals(new BigDecimal("66.67"), view.completionPercentage());
    }
    @Test void emptySubjectAndOverallReturnZero() {
        repo.subjectCounts = Optional.of(new ProgressCounts(1, 0, 0, 0));
        repo.overallCounts = new ProgressCounts(0, 0, 0, 0);
        assertEquals(new BigDecimal("0.00"), service.getSubjectProgress(A, 100).completionPercentage());
        assertEquals(new BigDecimal("0.00"), service.getOverallProgress(A).completionPercentage());
    }
    @Test void missingSubjectRejected() {
        error("RESOURCE_NOT_FOUND", () -> service.getSubjectProgress(A, 999));
        error("RESOURCE_NOT_FOUND", () -> service.getSubjectProgress(B, 100));
    }
    @Test void overallSummaryUsesTopicWeightedCounts() {
        repo.overallCounts = new ProgressCounts(2, 10, 3, 2);
        var view = service.getOverallProgress(A);
        assertEquals(2L, view.totalSubjects());
        assertEquals(10L, view.totalTopics());
        assertEquals(3L, view.completedTopics());
        assertEquals(2L, view.inProgressTopics());
        assertEquals(5L, view.notStartedTopics());
        assertEquals(new BigDecimal("30.00"), view.completionPercentage());
    }

    /** Substitute for JDBC. Tests service decisions, not SQL or real transaction locking. */
    private static final class FakeProgress extends TopicProgressRepository {
        final Map<Long, Long> owners = Map.of(TOPIC, A, DEPENDENT, A, FOREIGN, B);
        final Map<Long, TopicProgress> rows = new HashMap<>();
        final List<String> locks = new ArrayList<>();
        int writes;
        Optional<ProgressCounts> subjectCounts = Optional.empty();
        ProgressCounts overallCounts = new ProgressCounts(0, 0, 0, 0);
        FakeProgress() { super(null); }
        @Override public boolean topicExists(long studentId, long topicId) {
            return Objects.equals(owners.get(topicId), studentId);
        }
        @Override public boolean lockStudent(long studentId) {
            locks.add("student:" + studentId);
            return studentId == A || studentId == B;
        }
        @Override public boolean lockTopic(long studentId, long topicId) {
            locks.add("topic:" + studentId + ":" + topicId);
            return topicExists(studentId, topicId);
        }
        @Override public Optional<TopicProgress> findById(long studentId, long topicId) {
            return Optional.ofNullable(rows.get(topicId)).filter(row -> row.studentId() == studentId);
        }
        @Override public void save(TopicProgress row) {
            assertTrue(topicExists(row.studentId(), row.topicId()));
            locks.add("save:" + row.studentId() + ":" + row.topicId());
            rows.put(row.topicId(), row);
            writes++;
        }
        @Override public Optional<ProgressCounts> summarizeSubject(long studentId, long subjectId) {
            return studentId == A && subjectId == 100 ? subjectCounts : Optional.empty();
        }
        @Override public ProgressCounts summarizeOverall(long studentId) {
            return studentId == A ? overallCounts : new ProgressCounts(0, 0, 0, 0);
        }
    }
}
