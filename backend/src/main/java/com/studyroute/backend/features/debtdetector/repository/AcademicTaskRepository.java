package com.studyroute.backend.features.debtdetector.repository;

import com.studyroute.backend.features.debtdetector.model.AcademicTask;
import com.studyroute.backend.features.debtdetector.model.TaskStatus;
import com.studyroute.backend.features.debtdetector.model.TaskType;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class AcademicTaskRepository {

    private final JdbcTemplate jdbc;

    public AcademicTaskRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<AcademicTask> ROW_MAPPER =
            (rs, rowNum) -> new AcademicTask(
                    rs.getLong("task_id"),
                    rs.getLong("student_id"),
                    rs.getLong("subject_id"),
                    rs.getObject("topic_id", Long.class),
                    rs.getString("title"),
                    rs.getString("description"),
                    TaskType.valueOf(rs.getString("task_type")),
                    readInstant(rs, "deadline"),
                    rs.getInt("priority_level"),
                    rs.getInt("estimated_minutes"),
                    TaskStatus.valueOf(rs.getString("task_status")),
                    readInstant(rs, "completed_at"),
                    readInstant(rs, "created_at"),
                    readInstant(rs, "updated_at")
            );

    private static Instant readInstant(
            ResultSet rs, String column) throws SQLException {

        LocalDateTime value =
                rs.getObject(column, LocalDateTime.class);

        return value == null
                ? null
                : value.toInstant(ZoneOffset.UTC);
    }

    private static LocalDateTime utc(Instant value) {
        return value == null
                ? null
                : LocalDateTime.ofInstant(value, ZoneOffset.UTC);
    }

    public List<AcademicTask> findAllByStudent(long studentId) {

        return jdbc.query("""
                SELECT *
                FROM academic_tasks
                WHERE student_id = ?
                ORDER BY deadline IS NULL, deadline, task_id
                """,
                ROW_MAPPER,
                studentId);
    }

    public Optional<AcademicTask> findById(
            long studentId, long taskId) {

        return jdbc.query("""
                SELECT *
                FROM academic_tasks
                WHERE student_id = ?
                AND task_id = ?
                """,
                ROW_MAPPER,
                studentId,
                taskId
        ).stream().findFirst();
    }

    public long insert(AcademicTask task) {

        String sql = """
                INSERT INTO academic_tasks (
                    student_id,
                    subject_id,
                    topic_id,
                    title,
                    description,
                    task_type,
                    deadline,
                    priority_level,
                    estimated_minutes,
                    task_status,
                    completed_at,
                    created_at,
                    updated_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbc.update(connection -> {

            var statement = connection.prepareStatement(
                    sql,
                    java.sql.Statement.RETURN_GENERATED_KEYS
            );

            statement.setLong(1, task.studentId());
            statement.setLong(2, task.subjectId());
            statement.setObject(3, task.topicId());
            statement.setString(4, task.title());
            statement.setString(5, task.description());
            statement.setString(6, task.taskType().name());
            statement.setObject(7, utc(task.deadline()));
            statement.setInt(8, task.priorityLevel());
            statement.setInt(9, task.estimatedMinutes());
            statement.setString(10, task.taskStatus().name());
            statement.setObject(11, utc(task.completedAt()));
            statement.setObject(12, utc(task.createdAt()));
            statement.setObject(13, utc(task.updatedAt()));

            return statement;

        }, keyHolder);

        Number key = keyHolder.getKey();

        if (key == null) {
            throw new IllegalStateException(
                    "Academic task ID was not generated");
        }

        return key.longValue();
    }

    public boolean update(AcademicTask task) {

        int affectedRows = jdbc.update("""
                UPDATE academic_tasks
                SET subject_id = ?,
                    topic_id = ?,
                    title = ?,
                    description = ?,
                    task_type = ?,
                    deadline = ?,
                    priority_level = ?,
                    estimated_minutes = ?,
                    updated_at = ?
                WHERE student_id = ?
                AND task_id = ?
                """,
                task.subjectId(),
                task.topicId(),
                task.title(),
                task.description(),
                task.taskType().name(),
                utc(task.deadline()),
                task.priorityLevel(),
                task.estimatedMinutes(),
                utc(task.updatedAt()),
                task.studentId(),
                task.taskId()
        );

        return affectedRows > 0;
    }

    public boolean updateStatus(
            long studentId,
            long taskId,
            TaskStatus status,
            Instant updatedAt) {

        int affectedRows = jdbc.update("""
                UPDATE academic_tasks
                SET task_status = ?,
                    completed_at = CASE
                        WHEN ? = 'COMPLETED'
                        THEN COALESCE(completed_at, ?)
                        ELSE NULL
                    END,
                    updated_at = ?
                WHERE student_id = ?
                AND task_id = ?
                """,
                status.name(),
                status.name(),
                utc(updatedAt),
                utc(updatedAt),
                studentId,
                taskId
        );

        return affectedRows > 0;
    }

    public boolean delete(long studentId, long taskId) {

        int affectedRows = jdbc.update("""
                DELETE FROM academic_tasks
                WHERE student_id = ?
                AND task_id = ?
                """,
                studentId,
                taskId
        );

        return affectedRows > 0;
    }

    public List<AcademicTask> findOverdue(
            long studentId, Instant currentTime) {

        return jdbc.query("""
                SELECT *
                FROM academic_tasks
                WHERE student_id = ?
                AND deadline < ?
                AND task_status IN ('PENDING', 'IN_PROGRESS')
                ORDER BY deadline, task_id
                """,
                ROW_MAPPER,
                studentId,
                utc(currentTime)
        );
    }

    public List<AcademicTask> findUpcoming(
            long studentId,
            Instant currentTime,
            Instant endTime) {

        return jdbc.query("""
                SELECT *
                FROM academic_tasks
                WHERE student_id = ?
                AND deadline >= ?
                AND deadline <= ?
                AND task_status IN ('PENDING', 'IN_PROGRESS')
                ORDER BY deadline, task_id
                """,
                ROW_MAPPER,
                studentId,
                utc(currentTime),
                utc(endTime)
        );
    }
}