package com.studyroute.backend.features.routegenerator.repository;

import java.util.HashSet;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Minimal shared-data access for route services. Does not write progress or credentials. */
@Repository
public class RouteDataRepository {
    private final JdbcTemplate jdbc;
    public RouteDataRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /** Must be acquired before reading or modifying a student's graph in a write transaction. */
    public boolean lockStudent(long studentId) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Student lock requires an active transaction");
        }
        return !jdbc.queryForList("SELECT student_id FROM students WHERE student_id = ? FOR UPDATE", Long.class, studentId).isEmpty();
    }

    public Set<Long> completedTopicIds(long studentId) {
        return new HashSet<>(jdbc.queryForList("SELECT topic_id FROM topic_progress WHERE student_id = ? AND completion_status = 'COMPLETED'", Long.class, studentId));
    }
}
