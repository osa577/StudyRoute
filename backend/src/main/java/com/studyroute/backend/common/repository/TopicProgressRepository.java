package com.studyroute.backend.common.repository;

import com.studyroute.backend.common.model.TopicProgress;
import com.studyroute.backend.common.model.enums.CompletionStatus;
import java.time.LocalDateTime;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Shared, student-scoped progress persistence. */
@Repository
public class TopicProgressRepository {
    private final JdbcTemplate jdbc;
    private static final String COLUMNS = "p.student_id, p.topic_id, p.completion_status, "
            + "p.confidence_level, p.completed_at, p.updated_at";
    private static final RowMapper<TopicProgress> MAPPER = (rs, row) -> {
        int confidence = rs.getInt("confidence_level");
        Integer nullableConfidence = rs.wasNull() ? null : confidence;
        LocalDateTime completed = rs.getObject("completed_at", LocalDateTime.class);
        return new TopicProgress(rs.getLong("student_id"), rs.getLong("topic_id"),
                CompletionStatus.valueOf(rs.getString("completion_status")), nullableConfidence,
                completed == null ? null : completed.toInstant(ZoneOffset.UTC),
                rs.getObject("updated_at", LocalDateTime.class).toInstant(ZoneOffset.UTC));
    };

    public TopicProgressRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Optional<TopicProgress> findById(long studentId, long topicId) {
        return jdbc.query("SELECT " + COLUMNS + " FROM topic_progress p WHERE p.student_id = ? AND p.topic_id = ?",
                MAPPER, studentId, topicId).stream().findFirst();
    }

    public List<TopicProgress> findAllByStudentId(long studentId) {
        return List.copyOf(jdbc.query("SELECT " + COLUMNS + " FROM topic_progress p WHERE p.student_id = ? ORDER BY p.topic_id",
                MAPPER, studentId));
    }

    public List<TopicProgress> findAllBySubjectId(long studentId, long subjectId) {
        return List.copyOf(jdbc.query("SELECT " + COLUMNS + " FROM topic_progress p "
                + "JOIN topics t ON t.student_id = p.student_id AND t.topic_id = p.topic_id "
                + "WHERE p.student_id = ? AND t.subject_id = ? ORDER BY p.topic_id", MAPPER, studentId, subjectId));
    }
    /** Counts include topics without a stored progress row. */
    public record ProgressCounts(long totalSubjects, long totalTopics,
                                 long completedTopics, long inProgressTopics) {}

    private static final String SUMMARY_COLUMNS = """
            COUNT(DISTINCT s.subject_id) AS total_subjects,
            COUNT(t.topic_id) AS total_topics,
            COUNT(CASE WHEN p.completion_status = 'COMPLETED' THEN 1 END) AS completed_topics,
            COUNT(CASE WHEN p.completion_status = 'IN_PROGRESS' THEN 1 END) AS in_progress_topics
            """;
    private static final String SUMMARY_JOINS = """
            FROM subjects s
            LEFT JOIN topics t ON t.student_id = s.student_id AND t.subject_id = s.subject_id
            LEFT JOIN topic_progress p ON p.student_id = t.student_id AND p.topic_id = t.topic_id
            """;
    private static final RowMapper<ProgressCounts> SUMMARY_MAPPER = (rs, row) ->
            new ProgressCounts(rs.getLong("total_subjects"), rs.getLong("total_topics"),
                    rs.getLong("completed_topics"), rs.getLong("in_progress_topics"));

    /** A missing or foreign-owned subject returns empty; an owned empty subject returns zero topics. */
    public Optional<ProgressCounts> summarizeSubject(long studentId, long subjectId) {
        return jdbc.query("SELECT " + SUMMARY_COLUMNS + SUMMARY_JOINS
                + "WHERE s.student_id = ? AND s.subject_id = ? GROUP BY s.subject_id",
                SUMMARY_MAPPER, studentId, subjectId).stream().findFirst();
    }

    /** One aggregate query across every owned subject; never averages subject percentages. */
    public ProgressCounts summarizeOverall(long studentId) {
        return jdbc.query("SELECT " + SUMMARY_COLUMNS + SUMMARY_JOINS
                + "WHERE s.student_id = ?", SUMMARY_MAPPER, studentId).get(0);
    }

    /** The same student-row lock used by Route Generator graph mutations. */
    public boolean lockStudent(long studentId) {
        requireTransaction();
        return !jdbc.queryForList("SELECT student_id FROM students WHERE student_id = ? FOR UPDATE",
                Long.class, studentId).isEmpty();
    }

    public boolean topicExists(long studentId, long topicId) {
        return !jdbc.queryForList("SELECT topic_id FROM topics WHERE student_id = ? AND topic_id = ?",
                Long.class, studentId, topicId).isEmpty();
    }

    /** Acquire only after the student lock, to protect against concurrent topic deletion. */
    public boolean lockTopic(long studentId, long topicId) {
        requireTransaction();
        return !jdbc.queryForList("SELECT topic_id FROM topics WHERE student_id = ? AND topic_id = ? FOR UPDATE",
                Long.class, studentId, topicId).isEmpty();
    }

    /** Caller must hold the student and topic locks in the current transaction. */
    public void save(TopicProgress progress) {
        requireTransaction();
        jdbc.update("""
                INSERT INTO topic_progress
                    (student_id, topic_id, completion_status, confidence_level, completed_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE completion_status = VALUES(completion_status),
                    confidence_level = VALUES(confidence_level), completed_at = VALUES(completed_at),
                    updated_at = VALUES(updated_at)
                """, progress.studentId(), progress.topicId(), progress.completionStatus().name(),
                progress.confidenceLevel(), utc(progress.completedAt()), utc(progress.updatedAt()));
    }

    private static LocalDateTime utc(Instant instant) {
        return instant == null ? null : LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private static void requireTransaction() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Progress writes require an active transaction");
        }
    }
}
