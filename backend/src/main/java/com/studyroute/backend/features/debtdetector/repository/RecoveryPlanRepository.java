package com.studyroute.backend.features.debtdetector.repository;

import com.studyroute.backend.features.debtdetector.model.RecoveryPlan;
import com.studyroute.backend.features.debtdetector.model.RecoveryPlanStatus;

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
public class RecoveryPlanRepository {

    private final JdbcTemplate jdbc;

    public RecoveryPlanRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<RecoveryPlan> findAllByStudent(long studentId) {

        return jdbc.query("""
                SELECT *
                FROM recovery_plans
                WHERE student_id = ?
                ORDER BY generated_at DESC,
                         recovery_plan_id DESC
                """,
                this::mapRow,
                studentId);
    }

    public Optional<RecoveryPlan> findById(
            long studentId, long planId) {

        return jdbc.query("""
                SELECT *
                FROM recovery_plans
                WHERE student_id = ?
                  AND recovery_plan_id = ?
                """,
                this::mapRow,
                studentId, planId)
                .stream()
                .findFirst();
    }

    public Optional<RecoveryPlan> lockById(
            long studentId, long planId) {

        return jdbc.query("""
                SELECT *
                FROM recovery_plans
                WHERE student_id = ?
                  AND recovery_plan_id = ?
                FOR UPDATE
                """,
                this::mapRow,
                studentId, planId)
                .stream()
                .findFirst();
    }

    public long insert(RecoveryPlan plan) {

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbc.update(connection -> {

            PreparedStatement ps =
                    connection.prepareStatement("""
                        INSERT INTO recovery_plans (
                            student_id,
                            plan_title,
                            plan_status,
                            generated_at,
                            updated_at
                        )
                        VALUES (?, ?, ?, ?, ?)
                        """,
                        Statement.RETURN_GENERATED_KEYS);

            ps.setLong(1, plan.studentId());
            ps.setString(2, plan.planTitle());
            ps.setString(3, plan.planStatus().name());
            ps.setObject(4, toUtc(plan.generatedAt()));
            ps.setObject(5, toUtc(plan.updatedAt()));

            return ps;

        }, keyHolder);

        Number key = keyHolder.getKey();

        if (key == null) {
            throw new IllegalStateException(
                    "Recovery plan ID was not generated");
        }

        return key.longValue();
    }

    public boolean updateStatus(
            long studentId,
            long planId,
            RecoveryPlanStatus status,
            Instant now) {

        return jdbc.update("""
                UPDATE recovery_plans
                SET plan_status = ?,
                    updated_at = ?
                WHERE student_id = ?
                  AND recovery_plan_id = ?
                """,
                status.name(),
                toUtc(now),
                studentId,
                planId) > 0;
    }

    public void touch(
            long studentId, long planId, Instant now) {

        jdbc.update("""
                UPDATE recovery_plans
                SET updated_at = ?
                WHERE student_id = ?
                  AND recovery_plan_id = ?
                """,
                toUtc(now),
                studentId,
                planId);
    }

    private RecoveryPlan mapRow(
            ResultSet rs, int rowNum) throws SQLException {

        return new RecoveryPlan(
                rs.getLong("recovery_plan_id"),
                rs.getLong("student_id"),
                rs.getString("plan_title"),
                RecoveryPlanStatus.valueOf(
                        rs.getString("plan_status")),
                readInstant(rs, "generated_at"),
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