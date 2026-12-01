package com.studyroute.backend.features.whatifsimulator.repository;

import static com.studyroute.backend.features.whatifsimulator.repository.JdbcSupport.*;

import com.studyroute.backend.common.contract.ScheduleReader;
import com.studyroute.backend.common.model.StudySchedule;
import com.studyroute.backend.common.model.StudySession;
import com.studyroute.backend.common.model.enums.ScheduleStatus;
import com.studyroute.backend.common.model.enums.SessionStatus;
import com.studyroute.backend.features.whatifsimulator.algorithm.ActivityKey;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/** study_schedules and study_sessions persistence. Every query is scoped by the owning student. */
@Repository
public class StudyScheduleRepository implements ScheduleReader {
    private static final String SCHEDULE_SELECT = """
            SELECT schedule_id, student_id, schedule_name, start_date, end_date, schedule_status, version,
                   generated_at, updated_at
            FROM study_schedules
            """;
    private static final String SESSION_SELECT = """
            SELECT session_id, student_id, schedule_id, topic_id, task_id, recovery_item_id, starts_at, ends_at,
                   session_status, completed_at, created_at, updated_at
            FROM study_sessions
            """;
    private static final RowMapper<StudySchedule> SCHEDULE_MAPPER = (rs, row) -> new StudySchedule(
            rs.getLong("schedule_id"), rs.getLong("student_id"), rs.getString("schedule_name"),
            rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class),
            ScheduleStatus.valueOf(rs.getString("schedule_status")), rs.getInt("version"),
            instant(rs, "generated_at"), instant(rs, "updated_at"));
    private static final RowMapper<StudySession> SESSION_MAPPER = (rs, row) -> new StudySession(
            rs.getLong("session_id"), rs.getLong("student_id"), rs.getLong("schedule_id"),
            nullableLong(rs, "topic_id"), nullableLong(rs, "task_id"), nullableLong(rs, "recovery_item_id"),
            instant(rs, "starts_at"), instant(rs, "ends_at"), SessionStatus.valueOf(rs.getString("session_status")),
            instant(rs, "completed_at"), instant(rs, "created_at"), instant(rs, "updated_at"));

    private final JdbcTemplate jdbc;

    public StudyScheduleRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** One session to insert; exactly one of topicId/taskId/recoveryItemId is set. */
    public record NewSession(Long topicId, Long taskId, Long recoveryItemId, Instant startsAt, Instant endsAt) {
        public static NewSession of(ActivityKey key, Instant start, Instant end) {
            return switch (key.type()) {
                case TOPIC -> new NewSession(key.id(), null, null, start, end);
                case ACADEMIC_TASK -> new NewSession(null, key.id(), null, start, end);
                case RECOVERY_ITEM -> new NewSession(null, null, key.id(), start, end);
            };
        }
    }

    /**
     * Student-level lock (same row and order as the shared progress/graph writers). Serializes schedule,
     * availability and simulation writes of one student. Returns false if the student does not exist.
     */
    public boolean lockStudent(long studentId) {
        requireTransaction();
        return !jdbc.queryForList("SELECT student_id FROM students WHERE student_id = ? FOR UPDATE",
                Long.class, studentId).isEmpty();
    }

    public Optional<String> findTimezone(long studentId) {
        return jdbc.queryForList("SELECT timezone FROM students WHERE student_id = ?", String.class, studentId)
                .stream().findFirst();
    }

    // ---------- schedules ----------

    public Optional<StudySchedule> findById(long studentId, long scheduleId) {
        return jdbc.query(SCHEDULE_SELECT + " WHERE student_id = ? AND schedule_id = ?",
                SCHEDULE_MAPPER, studentId, scheduleId).stream().findFirst();
    }

    public List<StudySchedule> findAll(long studentId) {
        return List.copyOf(jdbc.query(SCHEDULE_SELECT + " WHERE student_id = ? ORDER BY generated_at DESC, schedule_id DESC",
                SCHEDULE_MAPPER, studentId));
    }

    @Override
    public Optional<StudySchedule> findActive(long studentId) {
        return jdbc.query(SCHEDULE_SELECT + " WHERE student_id = ? AND schedule_status = 'ACTIVE' ORDER BY schedule_id DESC",
                SCHEDULE_MAPPER, studentId).stream().findFirst();
    }

    public long insertSchedule(long studentId, String name, LocalDate startDate, LocalDate endDate,
                               ScheduleStatus status, Instant now) {
        requireTransaction();
        return JdbcSupport.insert(jdbc, """
                INSERT INTO study_schedules
                    (student_id, schedule_name, start_date, end_date, schedule_status, version, generated_at, updated_at)
                VALUES (?, ?, ?, ?, ?, 1, ?, ?)
                """, studentId, name, startDate, endDate, status.name(), utc(now), utc(now));
    }

    /** Optimistic update: changes status only if the version is still the expected one; bumps the version. */
    public int updateStatus(long studentId, long scheduleId, ScheduleStatus status, int expectedVersion, Instant now) {
        requireTransaction();
        return jdbc.update("""
                UPDATE study_schedules SET schedule_status = ?, version = version + 1, updated_at = ?
                WHERE student_id = ? AND schedule_id = ? AND version = ?
                """, status.name(), utc(now), studentId, scheduleId, expectedVersion);
    }

    /** Archives every ACTIVE schedule of the student except {@code keepId} (pass 0 to archive all). */
    public int archiveActive(long studentId, long keepId, Instant now) {
        requireTransaction();
        return jdbc.update("""
                UPDATE study_schedules SET schedule_status = 'ARCHIVED', version = version + 1, updated_at = ?
                WHERE student_id = ? AND schedule_status = 'ACTIVE' AND schedule_id <> ?
                """, utc(now), studentId, keepId);
    }

    public int incrementVersion(long studentId, long scheduleId, int expectedVersion, Instant now) {
        requireTransaction();
        return jdbc.update("""
                UPDATE study_schedules SET version = version + 1, updated_at = ?
                WHERE student_id = ? AND schedule_id = ? AND version = ?
                """, utc(now), studentId, scheduleId, expectedVersion);
    }

    // ---------- sessions ----------

    @Override
    public List<StudySession> findSessions(long studentId, long scheduleId) {
        return List.copyOf(jdbc.query(SESSION_SELECT + " WHERE student_id = ? AND schedule_id = ? ORDER BY starts_at, session_id",
                SESSION_MAPPER, studentId, scheduleId));
    }

    public Optional<StudySession> findSession(long studentId, long sessionId) {
        return jdbc.query(SESSION_SELECT + " WHERE student_id = ? AND session_id = ?", SESSION_MAPPER, studentId, sessionId)
                .stream().findFirst();
    }

    public void insertSessions(long studentId, long scheduleId, List<NewSession> sessions, Instant now) {
        requireTransaction();
        if (sessions.isEmpty()) return;
        List<Object[]> rows = new ArrayList<>(sessions.size());
        for (NewSession s : sessions) {
            rows.add(new Object[] {studentId, scheduleId, s.topicId(), s.taskId(), s.recoveryItemId(),
                    utc(s.startsAt()), utc(s.endsAt()), utc(now), utc(now)});
        }
        jdbc.batchUpdate("""
                INSERT INTO study_sessions
                    (student_id, schedule_id, topic_id, task_id, recovery_item_id, starts_at, ends_at,
                     session_status, completed_at, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'PLANNED', NULL, ?, ?)
                """, rows);
    }

    /** Only PLANNED sessions may change state; returns 0 if the session changed concurrently. */
    public int updateSessionStatus(long studentId, long sessionId, SessionStatus status, Instant completedAt, Instant now) {
        requireTransaction();
        return jdbc.update("""
                UPDATE study_sessions SET session_status = ?, completed_at = ?, updated_at = ?
                WHERE student_id = ? AND session_id = ? AND session_status = 'PLANNED'
                """, status.name(), utc(completedAt), utc(now), studentId, sessionId);
    }

    /**
     * Completed study minutes per activity across all of the student's schedules. Only COMPLETED sessions
     * give credit, so missed or cancelled work automatically returns to the remaining workload.
     */
    public Map<ActivityKey, Integer> completedMinutesByActivity(long studentId) {
        Map<ActivityKey, Integer> result = new HashMap<>();
        jdbc.query("""
                SELECT topic_id, task_id, recovery_item_id,
                       SUM(TIMESTAMPDIFF(MINUTE, starts_at, ends_at)) AS minutes
                FROM study_sessions
                WHERE student_id = ? AND session_status = 'COMPLETED'
                GROUP BY topic_id, task_id, recovery_item_id
                """, rs -> {
            Long topic = nullableLong(rs, "topic_id");
            Long task = nullableLong(rs, "task_id");
            Long recovery = nullableLong(rs, "recovery_item_id");
            ActivityKey key = topic != null ? ActivityKey.topic(topic)
                    : task != null ? ActivityKey.task(task) : ActivityKey.recovery(recovery);
            result.merge(key, (int) Math.min(Integer.MAX_VALUE, rs.getLong("minutes")), Integer::sum);
        }, studentId);
        return result;
    }
}
