package com.studyroute.backend.common.repository;

import com.studyroute.backend.common.contract.TopicReader;
import com.studyroute.backend.common.model.Topic;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/** Student-scoped, parameterized read queries; feature services remain the writers. */
@Repository
public class JdbcTopicReader implements TopicReader {
    private final JdbcTemplate jdbc;
    private static final String SELECT = "SELECT topic_id, student_id, subject_id, topic_name, description, estimated_minutes, created_at, updated_at FROM topics";
    private static final RowMapper<Topic> MAPPER = (rs, row) -> new Topic(
                    rs.getLong("topic_id"), rs.getLong("student_id"), rs.getLong("subject_id"),
                    rs.getString("topic_name"), rs.getString("description"), rs.getInt("estimated_minutes"),
                    rs.getObject("created_at", LocalDateTime.class).toInstant(ZoneOffset.UTC),
                    rs.getObject("updated_at", LocalDateTime.class).toInstant(ZoneOffset.UTC));

    public JdbcTopicReader(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public List<Topic> findByStudentId(long studentId) {
        return List.copyOf(jdbc.query(SELECT + " WHERE student_id = ? ORDER BY topic_id", MAPPER, studentId));
    }

    @Override
    public Optional<Topic> findById(long studentId, long topicId) {
        return jdbc.query(SELECT + " WHERE student_id = ? AND topic_id = ?",
                MAPPER, studentId, topicId).stream().findFirst();
    }

    @Override
    public List<Topic> findBySubjectId(long studentId, long subjectId) {
        return List.copyOf(jdbc.query(SELECT + " WHERE student_id = ? AND subject_id = ? ORDER BY topic_id",
                MAPPER, studentId, subjectId));
    }
}
