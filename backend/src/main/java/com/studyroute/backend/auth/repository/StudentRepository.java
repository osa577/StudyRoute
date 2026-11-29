package com.studyroute.backend.auth.repository;

import com.studyroute.backend.common.model.Student;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class StudentRepository {
    private static final String PROFILE_COLUMNS =
            "student_id, full_name, email, timezone, created_at, updated_at";

    private static final RowMapper<Student> PROFILE_MAPPER = (rs, row) -> new Student(
            rs.getLong("student_id"),
            rs.getString("full_name"),
            rs.getString("email"),
            rs.getString("timezone"),
            rs.getObject("created_at", LocalDateTime.class).toInstant(ZoneOffset.UTC),
            rs.getObject("updated_at", LocalDateTime.class).toInstant(ZoneOffset.UTC));

    private final JdbcTemplate jdbc;

    public StudentRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Student> findById(long studentId) {
        return jdbc.query("SELECT " + PROFILE_COLUMNS + " FROM students WHERE student_id = ?",
                PROFILE_MAPPER, studentId).stream().findFirst();
    }

    public Optional<Student> findByEmail(String email) {
        return jdbc.query("SELECT " + PROFILE_COLUMNS + " FROM students WHERE email = ?",
                PROFILE_MAPPER, email).stream().findFirst();
    }

    // Authentication module only. Never expose this value from an API or log it.
    public Optional<String> findPasswordHashById(long studentId) {
        return jdbc.query("SELECT password_hash FROM students WHERE student_id = ?",
                (rs, row) -> rs.getString("password_hash"), studentId).stream().findFirst();
    }

    // The authentication service must validate input and hash the password first.
    public long create(String fullName, String email, String passwordHash,
                       String timezone, Instant now) {
        requireHash(passwordHash);
        LocalDateTime utc = LocalDateTime.ofInstant(now, ZoneOffset.UTC);
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement("""
                    INSERT INTO students (full_name, email, password_hash, timezone, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3, passwordHash);
            ps.setString(4, timezone);
            ps.setObject(5, utc);
            ps.setObject(6, utc);
            return ps;
        }, keys);
        return Objects.requireNonNull(keys.getKey(), "Missing generated student ID").longValue();
    }

    public int updateProfile(long studentId, String fullName, String timezone, Instant now) {
        return jdbc.update("""
                UPDATE students SET full_name = ?, timezone = ?, updated_at = ?
                WHERE student_id = ?
                """, fullName, timezone, LocalDateTime.ofInstant(now, ZoneOffset.UTC), studentId);
    }

    // Compare-and-set avoids overwriting a concurrent password change.
    public int updatePasswordHash(long studentId, String expectedHash, String newHash, Instant now) {
        requireHash(expectedHash);
        requireHash(newHash);
        return jdbc.update("""
                UPDATE students SET password_hash = ?, updated_at = ?
                WHERE student_id = ? AND BINARY password_hash = BINARY ?
                """, newHash, LocalDateTime.ofInstant(now, ZoneOffset.UTC), studentId, expectedHash);
    }

    private static void requireHash(String hash) {
        if (hash == null || hash.isBlank() || hash.length() > 255) {
            throw new IllegalArgumentException("Invalid encoded credential");
        }
    }
}
