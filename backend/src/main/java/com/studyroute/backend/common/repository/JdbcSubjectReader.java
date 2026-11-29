package com.studyroute.backend.common.repository;

import com.studyroute.backend.common.contract.SubjectReader;
import com.studyroute.backend.common.model.Subject;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/** Student-scoped, parameterized read queries; feature services remain the writers. */
@Repository
public class JdbcSubjectReader implements SubjectReader {
    private final JdbcTemplate jdbc;
    private static final String SELECT = "SELECT subject_id, student_id, subject_name, description, created_at, updated_at FROM subjects";
    private static final RowMapper<Subject> MAPPER = (rs, row) -> new Subject(
                    rs.getLong("subject_id"), rs.getLong("student_id"),
                    rs.getString("subject_name"), rs.getString("description"),
                    rs.getObject("created_at", LocalDateTime.class).toInstant(ZoneOffset.UTC),
                    rs.getObject("updated_at", LocalDateTime.class).toInstant(ZoneOffset.UTC));

    public JdbcSubjectReader(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public List<Subject> findByStudentId(long studentId) {
        return List.copyOf(jdbc.query(SELECT + " WHERE student_id = ? ORDER BY subject_id", MAPPER, studentId));
    }

    @Override
    public Optional<Subject> findById(long studentId, long subjectId) {
        return jdbc.query(SELECT + " WHERE student_id = ? AND subject_id = ?",
                MAPPER, studentId, subjectId).stream().findFirst();
    }
}
