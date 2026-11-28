package com.studyroute.backend.features.routegenerator.repository;

import java.util.HashMap;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Read-only projection for topic API responses. Shared progress writes remain out of scope. */
@Repository
public class TopicProgressReadRepository {
    private final JdbcTemplate jdbc;
    public TopicProgressReadRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public record Progress(String completionStatus, Integer confidenceLevel) {}
    public Map<Long, Progress> findAll(long studentId) {
        Map<Long, Progress> result = new HashMap<>();
        jdbc.query("SELECT topic_id, completion_status, confidence_level FROM topic_progress WHERE student_id = ?",
                rs -> {
                    int value = rs.getInt("confidence_level");
                    Integer confidence = rs.wasNull() ? null : value;
                    result.put(rs.getLong("topic_id"), new Progress(rs.getString("completion_status"), confidence));
                }, studentId);
        return Map.copyOf(result);
    }
}
