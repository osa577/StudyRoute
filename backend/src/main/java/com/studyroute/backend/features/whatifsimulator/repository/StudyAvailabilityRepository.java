package com.studyroute.backend.features.whatifsimulator.repository;

import static com.studyroute.backend.features.whatifsimulator.repository.JdbcSupport.*;

import com.studyroute.backend.common.contract.AvailabilityReader;
import com.studyroute.backend.common.model.StudyAvailability;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/**
 * study_availability persistence. The table keeps the reviewed TIME columns; this repository converts
 * explicitly between TIME and integer minutes, including the 24:00:00 end-of-day boundary.
 */
@Repository
public class StudyAvailabilityRepository implements AvailabilityReader {
    private static final String SELECT = """
            SELECT availability_id, student_id, available_date,
                   TIME_TO_SEC(start_time) DIV 60 AS start_minute,
                   TIME_TO_SEC(end_time) DIV 60 AS end_minute,
                   is_preferred, created_at, updated_at
            FROM study_availability
            """;
    private static final String ORDER = " ORDER BY available_date, start_time";
    private static final RowMapper<StudyAvailability> MAPPER = (rs, row) -> new StudyAvailability(
            rs.getLong("availability_id"), rs.getLong("student_id"), rs.getObject("available_date", LocalDate.class),
            rs.getInt("start_minute"), rs.getInt("end_minute"), rs.getBoolean("is_preferred"),
            instant(rs, "created_at"), instant(rs, "updated_at"));

    private final JdbcTemplate jdbc;

    public StudyAvailabilityRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<StudyAvailability> findByDateRange(long studentId, LocalDate from, LocalDate to) {
        return List.copyOf(jdbc.query(SELECT + " WHERE student_id = ? AND available_date BETWEEN ? AND ?" + ORDER,
                MAPPER, studentId, from, to));
    }

    public List<StudyAvailability> findAll(long studentId) {
        return List.copyOf(jdbc.query(SELECT + " WHERE student_id = ?" + ORDER, MAPPER, studentId));
    }

    public Optional<StudyAvailability> findById(long studentId, long availabilityId) {
        return jdbc.query(SELECT + " WHERE student_id = ? AND availability_id = ?", MAPPER, studentId, availabilityId)
                .stream().findFirst();
    }

    public List<StudyAvailability> findByDate(long studentId, LocalDate date) {
        return List.copyOf(jdbc.query(SELECT + " WHERE student_id = ? AND available_date = ?" + ORDER,
                MAPPER, studentId, date));
    }

    /** Caller must hold the student lock so the overlap check and the insert are atomic. */
    public long insert(long studentId, LocalDate date, int startMinute, int endMinute, boolean preferred, Instant now) {
        requireTransaction();
        return JdbcSupport.insert(jdbc, """
                INSERT INTO study_availability
                    (student_id, available_date, start_time, end_time, is_preferred, created_at, updated_at)
                VALUES (?, ?, SEC_TO_TIME(? * 60), SEC_TO_TIME(? * 60), ?, ?, ?)
                """, studentId, date, startMinute, endMinute, preferred, utc(now), utc(now));
    }

    public int update(long studentId, long availabilityId, LocalDate date, int startMinute, int endMinute,
                      boolean preferred, Instant now) {
        requireTransaction();
        return jdbc.update("""
                UPDATE study_availability
                SET available_date = ?, start_time = SEC_TO_TIME(? * 60), end_time = SEC_TO_TIME(? * 60),
                    is_preferred = ?, updated_at = ?
                WHERE student_id = ? AND availability_id = ?
                """, date, startMinute, endMinute, preferred, utc(now), studentId, availabilityId);
    }

    public int delete(long studentId, long availabilityId) {
        requireTransaction();
        return jdbc.update("DELETE FROM study_availability WHERE student_id = ? AND availability_id = ?",
                studentId, availabilityId);
    }

    public int deleteByDate(long studentId, LocalDate date) {
        requireTransaction();
        return jdbc.update("DELETE FROM study_availability WHERE student_id = ? AND available_date = ?", studentId, date);
    }
}
