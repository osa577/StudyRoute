package com.studyroute.backend.features.routegenerator.repository;

import com.studyroute.backend.common.model.Subject;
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

/** SQL persistence only; authorization and transactions belong to the service. */
@Repository
public class SubjectRepository {
    private final JdbcTemplate jdbc;
    private static final String COLUMNS = "subject_id, student_id, subject_name, description, created_at, updated_at";
    private static final RowMapper<Subject> MAPPER = (rs, row) -> new Subject(
            rs.getLong("subject_id"), rs.getLong("student_id"), rs.getString("subject_name"),
            rs.getString("description"), rs.getObject("created_at", LocalDateTime.class).toInstant(ZoneOffset.UTC),
            rs.getObject("updated_at", LocalDateTime.class).toInstant(ZoneOffset.UTC));

    public SubjectRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<Subject> findAllByStudentId(long studentId) {
        return jdbc.query("SELECT " + COLUMNS + " FROM subjects WHERE student_id = ? ORDER BY subject_id", MAPPER, studentId);
    }

    public Optional<Subject> findById(long studentId, long subjectId) {
        return jdbc.query("SELECT " + COLUMNS + " FROM subjects WHERE student_id = ? AND subject_id = ?", MAPPER, studentId, subjectId)
                .stream().findFirst();
    }

    public long create(long studentId, String subjectName, String description, Instant now) {
        // Validate fields using the same rules as the persisted model; ID 1 is only a validation placeholder.
        Subject input = new Subject(1, studentId, subjectName, description, now, now);
        LocalDateTime utc = LocalDateTime.ofInstant(now, ZoneOffset.UTC);
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement("INSERT INTO subjects (student_id, subject_name, description, created_at, updated_at) VALUES (?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, studentId);
            ps.setString(2, input.subjectName());
            ps.setString(3, input.description());
            ps.setObject(4, utc);
            ps.setObject(5, utc);
            return ps;
        }, keys);
        return Objects.requireNonNull(keys.getKey(), "No generated subject ID").longValue();
    }

    public int update(long studentId, long subjectId, String subjectName, String description, Instant now) {
        Subject input = new Subject(subjectId, studentId, subjectName, description, now, now);
        return jdbc.update("UPDATE subjects SET subject_name = ?, description = ?, updated_at = ? WHERE student_id = ? AND subject_id = ?",
                input.subjectName(), input.description(), LocalDateTime.ofInstant(now, ZoneOffset.UTC), studentId, subjectId);
    }

    public int delete(long studentId, long subjectId) {
        return jdbc.update("DELETE FROM subjects WHERE student_id = ? AND subject_id = ?", studentId, subjectId);
    }
}
