package com.studyroute.backend.features.routegenerator.repository;

import com.studyroute.backend.common.model.Topic;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** Student-scoped persistence for learning topics. */
@Repository
public class TopicRepository {
    private final JdbcTemplate jdbc;
    private static final String COLUMNS = "topic_id, student_id, subject_id, topic_name, description, estimated_minutes, created_at, updated_at";
    private static final RowMapper<Topic> MAPPER = (rs, row) -> new Topic(
            rs.getLong("topic_id"), rs.getLong("student_id"), rs.getLong("subject_id"), rs.getString("topic_name"),
            rs.getString("description"), rs.getInt("estimated_minutes"),
            rs.getObject("created_at", LocalDateTime.class).toInstant(ZoneOffset.UTC),
            rs.getObject("updated_at", LocalDateTime.class).toInstant(ZoneOffset.UTC));

    public TopicRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<Topic> findAllByStudentId(long studentId) {
        return jdbc.query("SELECT " + COLUMNS + " FROM topics WHERE student_id = ? ORDER BY topic_id", MAPPER, studentId);
    }

    public List<Topic> findAllBySubjectId(long studentId, long subjectId) {
        return jdbc.query("SELECT " + COLUMNS + " FROM topics WHERE student_id = ? AND subject_id = ? ORDER BY topic_id", MAPPER, studentId, subjectId);
    }

    public Optional<Topic> findById(long studentId, long topicId) {
        return jdbc.query("SELECT " + COLUMNS + " FROM topics WHERE student_id = ? AND topic_id = ?", MAPPER, studentId, topicId)
                .stream().findFirst();
    }

    public long create(long studentId, long subjectId, String topicName, String description, int estimatedMinutes, Instant now) {
        Topic input = new Topic(1, studentId, subjectId, topicName, description, estimatedMinutes, now, now);
        LocalDateTime utc = LocalDateTime.ofInstant(now, ZoneOffset.UTC);
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement("INSERT INTO topics (student_id, subject_id, topic_name, description, estimated_minutes, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, studentId);
            ps.setLong(2, subjectId);
            ps.setString(3, input.topicName());
            ps.setString(4, input.description());
            ps.setInt(5, input.estimatedMinutes());
            ps.setObject(6, utc);
            ps.setObject(7, utc);
            return ps;
        }, keys);
        return Objects.requireNonNull(keys.getKey(), "No generated topic ID").longValue();
    }

    // subjectId is a scope guard, not an editable field.
    public int update(long studentId, long subjectId, long topicId, String topicName, String description, int estimatedMinutes, Instant now) {
        Topic input = new Topic(topicId, studentId, subjectId, topicName, description, estimatedMinutes, now, now);
        return jdbc.update("UPDATE topics SET topic_name = ?, description = ?, estimated_minutes = ?, updated_at = ? WHERE student_id = ? AND subject_id = ? AND topic_id = ?",
                input.topicName(), input.description(), input.estimatedMinutes(), LocalDateTime.ofInstant(now, ZoneOffset.UTC), studentId, subjectId, topicId);
    }

    public int delete(long studentId, long topicId) {
        return jdbc.update("DELETE FROM topics WHERE student_id = ? AND topic_id = ?", studentId, topicId);
    }
}
