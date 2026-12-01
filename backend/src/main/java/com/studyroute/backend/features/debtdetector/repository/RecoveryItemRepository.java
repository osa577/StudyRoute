package com.studyroute.backend.features.debtdetector.repository;

import com.studyroute.backend.features.debtdetector.model.RecoveryItem;
import com.studyroute.backend.features.debtdetector.model.RecoveryItemStatus;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class RecoveryItemRepository {

    private final JdbcTemplate jdbc;

    public RecoveryItemRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<RecoveryItem> findByPlanId(
            long studentId, long planId) {

        return jdbc.query("""
                SELECT *
                FROM recovery_items
                WHERE student_id = ?
                  AND recovery_plan_id = ?
                ORDER BY priority_key ASC,
                         recovery_item_id ASC
                """,
                this::mapRow,
                studentId, planId);
    }

    public Optional<RecoveryItem> findById(
            long studentId, long itemId) {

        return jdbc.query("""
                SELECT *
                FROM recovery_items
                WHERE student_id = ?
                  AND recovery_item_id = ?
                """,
                this::mapRow,
                studentId, itemId)
                .stream()
                .findFirst();
    }

    public long insert(RecoveryItem item) {

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbc.update(connection -> {

            PreparedStatement ps =
                    connection.prepareStatement("""
                        INSERT INTO recovery_items (
                            student_id,
                            recovery_plan_id,
                            topic_id,
                            activity_title,
                            recommendation,
                            debt_reason,
                            priority_key,
                            estimated_minutes,
                            recovery_status,
                            completed_at,
                            created_at,
                            updated_at
                        )
                        VALUES (
                            ?, ?, ?, ?, ?, ?, ?,
                            ?, ?, ?, ?, ?
                        )
                        """,
                        Statement.RETURN_GENERATED_KEYS);

            ps.setLong(1, item.studentId());
            ps.setLong(2, item.recoveryPlanId());
            ps.setLong(3, item.topicId());
            ps.setString(4, item.activityTitle());
            ps.setString(5, item.recommendation());
            ps.setString(6, item.debtReason());
            ps.setInt(7, item.priorityKey());
            ps.setInt(8, item.estimatedMinutes());
            ps.setString(9, item.recoveryStatus().name());
            ps.setObject(10, toUtc(item.completedAt()));
            ps.setObject(11, toUtc(item.createdAt()));
            ps.setObject(12, toUtc(item.updatedAt()));

            return ps;

        }, keyHolder);

        Number key = keyHolder.getKey();

        if (key == null) {
            throw new IllegalStateException(
                    "Recovery item ID was not generated");
        }

        return key.longValue();
    }

    public boolean updateStatus(
            long studentId,
            long itemId,
            RecoveryItemStatus status,
            Instant now) {

        return jdbc.update("""
                UPDATE recovery_items
                SET recovery_status = ?,
                    completed_at = CASE
                        WHEN ? = 'COMPLETED'
                        THEN COALESCE(completed_at, ?)
                        ELSE NULL
                    END,
                    updated_at = ?
                WHERE student_id = ?
                  AND recovery_item_id = ?
                """,
                status.name(),
                status.name(),
                toUtc(now),
                toUtc(now),
                studentId,
                itemId) > 0;
    }

    private RecoveryItem mapRow(
            ResultSet rs, int rowNum) throws SQLException {

        return new RecoveryItem(
                rs.getLong("recovery_item_id"),
                rs.getLong("student_id"),
                rs.getLong("recovery_plan_id"),
                rs.getLong("topic_id"),
                rs.getString("activity_title"),
                rs.getString("recommendation"),
                rs.getString("debt_reason"),
                rs.getInt("priority_key"),
                rs.getInt("estimated_minutes"),
                RecoveryItemStatus.valueOf(
                        rs.getString("recovery_status")),
                readInstant(rs, "completed_at"),
                readInstant(rs, "created_at"),
                readInstant(rs, "updated_at")
        );
    }

    private static LocalDateTime toUtc(Instant value) {

        return value == null
                ? null
                : LocalDateTime.ofInstant(
                        value, ZoneOffset.UTC);
    }

    private static Instant readInstant(
            ResultSet rs, String column)
            throws SQLException {

        LocalDateTime value =
                rs.getObject(column, LocalDateTime.class);

        return value == null
                ? null
                : value.toInstant(ZoneOffset.UTC);
    }
}