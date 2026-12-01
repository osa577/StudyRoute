package com.studyroute.backend.features.whatifsimulator.repository;

import static com.studyroute.backend.features.whatifsimulator.repository.JdbcSupport.*;

import com.studyroute.backend.features.whatifsimulator.model.ScenarioStatus;
import com.studyroute.backend.features.whatifsimulator.model.ScenarioType;
import com.studyroute.backend.features.whatifsimulator.model.SimulationScenario;
import com.studyroute.backend.features.whatifsimulator.model.SimulationSession;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/** simulation_scenarios and simulation_sessions persistence. Never writes the original schedule tables. */
@Repository
public class SimulationRepository {
    private static final String SCENARIO_SELECT = """
            SELECT scenario_id, student_id, base_schedule_id, accepted_schedule_id, base_schedule_version,
                   scenario_name, scenario_type, description, changes_json, result_summary_json,
                   scenario_status, created_at, accepted_at
            FROM simulation_scenarios
            """;
    private static final String SESSION_SELECT = """
            SELECT simulation_session_id, student_id, scenario_id, source_session_id, topic_id, task_id,
                   recovery_item_id, proposed_start, proposed_end, change_reason, created_at
            FROM simulation_sessions
            """;
    private static final RowMapper<SimulationScenario> SCENARIO_MAPPER = (rs, row) -> new SimulationScenario(
            rs.getLong("scenario_id"), rs.getLong("student_id"), rs.getLong("base_schedule_id"),
            nullableLong(rs, "accepted_schedule_id"), rs.getInt("base_schedule_version"), rs.getString("scenario_name"),
            ScenarioType.valueOf(rs.getString("scenario_type")), rs.getString("description"),
            rs.getString("changes_json"), rs.getString("result_summary_json"),
            ScenarioStatus.valueOf(rs.getString("scenario_status")), instant(rs, "created_at"), instant(rs, "accepted_at"));
    private static final RowMapper<SimulationSession> SESSION_MAPPER = (rs, row) -> new SimulationSession(
            rs.getLong("simulation_session_id"), rs.getLong("student_id"), rs.getLong("scenario_id"),
            nullableLong(rs, "source_session_id"), nullableLong(rs, "topic_id"), nullableLong(rs, "task_id"),
            nullableLong(rs, "recovery_item_id"), instant(rs, "proposed_start"), instant(rs, "proposed_end"),
            rs.getString("change_reason"), instant(rs, "created_at"));

    private final JdbcTemplate jdbc;

    public SimulationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record NewSimulationSession(Long sourceSessionId, Long topicId, Long taskId, Long recoveryItemId,
                                       Instant proposedStart, Instant proposedEnd, String changeReason) {}

    public long insertScenario(long studentId, long baseScheduleId, int baseScheduleVersion, String name,
                               ScenarioType type, String description, String changesJson, Instant now) {
        requireTransaction();
        return JdbcSupport.insert(jdbc, """
                INSERT INTO simulation_scenarios
                    (student_id, base_schedule_id, accepted_schedule_id, base_schedule_version, scenario_name,
                     scenario_type, description, changes_json, result_summary_json, scenario_status, created_at, accepted_at)
                VALUES (?, ?, NULL, ?, ?, ?, ?, ?, NULL, 'DRAFT', ?, NULL)
                """, studentId, baseScheduleId, baseScheduleVersion, name, type.name(), description, changesJson, utc(now));
    }

    public Optional<SimulationScenario> findScenario(long studentId, long scenarioId) {
        return jdbc.query(SCENARIO_SELECT + " WHERE student_id = ? AND scenario_id = ?", SCENARIO_MAPPER, studentId, scenarioId)
                .stream().findFirst();
    }

    public List<SimulationScenario> findScenarios(long studentId) {
        return List.copyOf(jdbc.query(SCENARIO_SELECT + " WHERE student_id = ? ORDER BY created_at DESC, scenario_id DESC",
                SCENARIO_MAPPER, studentId));
    }

    public int markGenerated(long studentId, long scenarioId, String resultJson) {
        requireTransaction();
        return jdbc.update("""
                UPDATE simulation_scenarios SET scenario_status = 'GENERATED', result_summary_json = ?
                WHERE student_id = ? AND scenario_id = ? AND scenario_status IN ('DRAFT', 'GENERATED')
                """, resultJson, studentId, scenarioId);
    }

    public int markAccepted(long studentId, long scenarioId, long acceptedScheduleId, Instant acceptedAt) {
        requireTransaction();
        return jdbc.update("""
                UPDATE simulation_scenarios
                SET scenario_status = 'ACCEPTED', accepted_schedule_id = ?, accepted_at = ?
                WHERE student_id = ? AND scenario_id = ? AND scenario_status = 'GENERATED'
                """, acceptedScheduleId, utc(acceptedAt), studentId, scenarioId);
    }

    public int markDiscarded(long studentId, long scenarioId) {
        requireTransaction();
        return jdbc.update("""
                UPDATE simulation_scenarios SET scenario_status = 'DISCARDED'
                WHERE student_id = ? AND scenario_id = ? AND scenario_status IN ('DRAFT', 'GENERATED')
                """, studentId, scenarioId);
    }

    public List<SimulationSession> findSessions(long studentId, long scenarioId) {
        return List.copyOf(jdbc.query(SESSION_SELECT + " WHERE student_id = ? AND scenario_id = ? ORDER BY proposed_start, simulation_session_id",
                SESSION_MAPPER, studentId, scenarioId));
    }

    public int deleteSessions(long studentId, long scenarioId) {
        requireTransaction();
        return jdbc.update("DELETE FROM simulation_sessions WHERE student_id = ? AND scenario_id = ?", studentId, scenarioId);
    }

    public void insertSessions(long studentId, long scenarioId, List<NewSimulationSession> sessions, Instant now) {
        requireTransaction();
        if (sessions.isEmpty()) return;
        List<Object[]> rows = new ArrayList<>(sessions.size());
        for (NewSimulationSession s : sessions) {
            rows.add(new Object[] {studentId, scenarioId, s.sourceSessionId(), s.topicId(), s.taskId(), s.recoveryItemId(),
                    utc(s.proposedStart()), utc(s.proposedEnd()), s.changeReason(), utc(now)});
        }
        jdbc.batchUpdate("""
                INSERT INTO simulation_sessions
                    (student_id, scenario_id, source_session_id, topic_id, task_id, recovery_item_id,
                     proposed_start, proposed_end, change_reason, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, rows);
    }
}
