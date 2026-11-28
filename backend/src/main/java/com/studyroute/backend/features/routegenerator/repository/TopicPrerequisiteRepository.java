package com.studyroute.backend.features.routegenerator.repository;

import com.studyroute.backend.common.model.TopicPrerequisite;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/** Persistence of directed edges; the service must validate acyclicity before insertion. */
@Repository
public class TopicPrerequisiteRepository {
    private final JdbcTemplate jdbc;
    private static final String COLUMNS = "student_id, prerequisite_topic_id, dependent_topic_id, created_at";
    private static final RowMapper<TopicPrerequisite> MAPPER = (rs, row) -> new TopicPrerequisite(
            rs.getLong("student_id"), rs.getLong("prerequisite_topic_id"), rs.getLong("dependent_topic_id"),
            rs.getObject("created_at", LocalDateTime.class).toInstant(ZoneOffset.UTC));

    public TopicPrerequisiteRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<TopicPrerequisite> findAllByStudentId(long studentId) {
        return jdbc.query("SELECT " + COLUMNS + " FROM topic_prerequisites WHERE student_id = ? ORDER BY prerequisite_topic_id, dependent_topic_id", MAPPER, studentId);
    }

    public List<TopicPrerequisite> findPrerequisites(long studentId, long topicId) {
        return jdbc.query("SELECT " + COLUMNS + " FROM topic_prerequisites WHERE student_id = ? AND dependent_topic_id = ? ORDER BY prerequisite_topic_id", MAPPER, studentId, topicId);
    }

    public List<TopicPrerequisite> findDependents(long studentId, long topicId) {
        return jdbc.query("SELECT " + COLUMNS + " FROM topic_prerequisites WHERE student_id = ? AND prerequisite_topic_id = ? ORDER BY dependent_topic_id", MAPPER, studentId, topicId);
    }

    public boolean exists(long studentId, long prerequisiteTopicId, long dependentTopicId) {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM topic_prerequisites WHERE student_id = ? AND prerequisite_topic_id = ? AND dependent_topic_id = ?", Long.class,
                studentId, prerequisiteTopicId, dependentTopicId);
        return count != null && count > 0;
    }

    /** Only call within the service transaction after ownership and cycle validation. */
    public int insertValidatedEdge(TopicPrerequisite edge) {
        return jdbc.update("INSERT INTO topic_prerequisites (student_id, prerequisite_topic_id, dependent_topic_id, created_at) VALUES (?, ?, ?, ?)",
                edge.studentId(), edge.prerequisiteTopicId(), edge.dependentTopicId(), LocalDateTime.ofInstant(edge.createdAt(), ZoneOffset.UTC));
    }

    public int delete(long studentId, long prerequisiteTopicId, long dependentTopicId) {
        return jdbc.update("DELETE FROM topic_prerequisites WHERE student_id = ? AND prerequisite_topic_id = ? AND dependent_topic_id = ?", studentId, prerequisiteTopicId, dependentTopicId);
    }
}
