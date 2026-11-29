package com.studyroute.backend.common.repository;

import com.studyroute.backend.common.contract.PrerequisiteReader;
import com.studyroute.backend.common.model.TopicPrerequisite;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Reads the full owned graph, without discarding cross-subject dependencies. */
@Repository
public class JdbcPrerequisiteReader implements PrerequisiteReader {
    private final JdbcTemplate jdbc;
    public JdbcPrerequisiteReader(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public List<TopicPrerequisite> findByStudentId(long studentId) {
        return List.copyOf(jdbc.query("""
                SELECT student_id, prerequisite_topic_id, dependent_topic_id, created_at
                FROM topic_prerequisites WHERE student_id = ?
                ORDER BY prerequisite_topic_id, dependent_topic_id
                """, (rs, row) -> new TopicPrerequisite(rs.getLong("student_id"),
                rs.getLong("prerequisite_topic_id"), rs.getLong("dependent_topic_id"),
                rs.getObject("created_at", LocalDateTime.class).toInstant(ZoneOffset.UTC)), studentId));
    }
}
