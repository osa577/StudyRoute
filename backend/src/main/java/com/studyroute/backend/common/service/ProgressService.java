package com.studyroute.backend.common.service;

import com.studyroute.backend.common.model.TopicProgress;
import com.studyroute.backend.common.model.enums.CompletionStatus;
import com.studyroute.backend.common.repository.TopicProgressRepository;
import java.time.Instant;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Canonical progress writer for all StudyRoute features. Identity must come from trusted authentication. */
@Service
public class ProgressService {
    private final TopicProgressRepository repository;
    private static final long MAX_SAFE_ID = 9_007_199_254_740_991L;

    public ProgressService(TopicProgressRepository repository) {
        this.repository = repository;
    }

    /** Distinguishes omitted properties from explicitly supplied null values. */
    public record ProgressPatch(boolean statusPresent, CompletionStatus completionStatus,
                                boolean confidencePresent, Integer confidenceLevel) {}

    /** A missing row has a logical status but no fabricated persisted timestamp. */
    public record ProgressView(long topicId, CompletionStatus completionStatus,
                               Integer confidenceLevel, Instant completedAt) {
        static ProgressView from(TopicProgress row) {
            return new ProgressView(row.topicId(), row.completionStatus(),
                    row.confidenceLevel(), row.completedAt());
        }
        static ProgressView initial(long topicId) {
            return new ProgressView(topicId, CompletionStatus.NOT_STARTED, null, null);
        }
    }

    @Transactional(readOnly = true)
    public ProgressView getTopicProgress(long studentId, long topicId) {
        requireId(studentId); requireId(topicId);
        if (!repository.topicExists(studentId, topicId)) throw missing();
        return repository.findById(studentId, topicId).map(ProgressView::from)
                .orElseGet(() -> ProgressView.initial(topicId));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ProgressView updateTopicProgress(long studentId, long topicId, ProgressPatch patch) {
        requireId(studentId); requireId(topicId);
        if (patch == null) throw invalid("Progress patch is required");
        if (patch.statusPresent() && patch.completionStatus() == null)
            throw invalid("Completion status must not be null");
        if (patch.confidencePresent() && patch.confidenceLevel() != null
                && (patch.confidenceLevel() < 0 || patch.confidenceLevel() > 100))
            throw invalid("Confidence must be between 0 and 100 or null");
        // Same lock order as the graph writer: student first, then owned topic.
        if (!repository.lockStudent(studentId) || !repository.lockTopic(studentId, topicId))
            throw missing();
        var old = repository.findById(studentId, topicId);
        ProgressView previous = old.map(ProgressView::from).orElseGet(() -> ProgressView.initial(topicId));
        CompletionStatus status = patch.statusPresent() ? patch.completionStatus() : previous.completionStatus();
        Integer confidence = patch.confidencePresent() ? patch.confidenceLevel() : previous.confidenceLevel();
        // Idempotent or empty patches do not fabricate a new row or alter timestamps.
        if (status == previous.completionStatus() && Objects.equals(confidence, previous.confidenceLevel()))
            return previous;
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant completedAt = status == CompletionStatus.COMPLETED
                ? (previous.completedAt() == null ? now : previous.completedAt()) : null;
        // Do not cascade progress edits to dependent topics; the route algorithm reports inconsistencies.
        repository.save(new TopicProgress(studentId, topicId, status, confidence, completedAt, now));
        return repository.findById(studentId, topicId).map(ProgressView::from)
                .orElseThrow(() -> new IllegalStateException("Progress write could not be read back"));
    }

    /** Flat response DTO for subject progress; all counts refer to the authenticated student's topics. */
    public record SubjectProgressSummary(long subjectId, long totalTopics, long completedTopics,
                                         long inProgressTopics, long notStartedTopics,
                                         BigDecimal completionPercentage) {}

    /** Overall progress is weighted by topic count, not by subject count. */
    public record OverallProgressSummary(long totalSubjects, long totalTopics, long completedTopics,
                                         long inProgressTopics, long notStartedTopics,
                                         BigDecimal completionPercentage) {}

    @Transactional(readOnly = true)
    public SubjectProgressSummary getSubjectProgress(long studentId, long subjectId) {
        requireId(studentId); requireId(subjectId);
        var counts = repository.summarizeSubject(studentId, subjectId).orElseThrow(ProgressService::missing);
        return new SubjectProgressSummary(subjectId, counts.totalTopics(), counts.completedTopics(),
                counts.inProgressTopics(), notStarted(counts), percentage(counts));
    }

    @Transactional(readOnly = true)
    public OverallProgressSummary getOverallProgress(long studentId) {
        requireId(studentId);
        var counts = repository.summarizeOverall(studentId);
        return new OverallProgressSummary(counts.totalSubjects(), counts.totalTopics(), counts.completedTopics(),
                counts.inProgressTopics(), notStarted(counts), percentage(counts));
    }

    private static long notStarted(TopicProgressRepository.ProgressCounts counts) {
        return counts.totalTopics() - counts.completedTopics() - counts.inProgressTopics();
    }

    private static BigDecimal percentage(TopicProgressRepository.ProgressCounts counts) {
        if (counts.totalTopics() == 0) return BigDecimal.ZERO.setScale(2);
        return BigDecimal.valueOf(counts.completedTopics()).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(counts.totalTopics()), 2, RoundingMode.HALF_UP);
    }

    private static void requireId(long id) {
        if (id <= 0 || id > MAX_SAFE_ID) throw invalid("Identifier is outside the supported range");
    }
    private static ProgressServiceException invalid(String message) {
        return new ProgressServiceException("VALIDATION_ERROR", message);
    }
    private static ProgressServiceException missing() {
        return new ProgressServiceException("RESOURCE_NOT_FOUND", "Resource not found");
    }
}
