package com.studyroute.backend.features.whatifsimulator.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Request and response DTOs for the availability, schedule, session and simulation APIs
 * (rest-api-contracts.md sections 17-19). Request fields are boxed so missing values can be reported
 * as validation errors instead of silently becoming 0 or false.
 */
public final class SimulatorDtos {
    private SimulatorDtos() {}

    // ---------- common ----------

    public record Success<T>(boolean success, String message, T data) {}

    public record FieldError(String field, String message) {}

    // ---------- availability ----------

    public record AvailabilityRequest(LocalDate availableDate, Integer startMinute, Integer endMinute, Boolean preferred) {}

    public record AvailabilityView(long availabilityId, LocalDate availableDate, int startMinute, int endMinute,
                                   boolean preferred, int availableMinutes) {}

    // ---------- schedules and sessions ----------

    public record GenerateScheduleRequest(String scheduleName, LocalDate startDate, LocalDate endDate,
                                          Boolean includeAcademicTasks, Boolean includeRecoveryActivities,
                                          Boolean includeLearningTopics) {}

    public record ScheduleStatusRequest(String scheduleStatus, Integer expectedVersion) {}

    public record SessionStatusRequest(String sessionStatus, Integer expectedScheduleVersion) {}

    public record ScheduleView(long scheduleId, String scheduleName, LocalDate startDate, LocalDate endDate,
                               String scheduleStatus, int version, Instant generatedAt, Instant updatedAt) {}

    public record SessionView(long sessionId, long scheduleId, Long topicId, Long taskId, Long recoveryItemId,
                              String activityType, String activityTitle, Instant startsAt, Instant endsAt,
                              long durationMinutes, String sessionStatus, Instant completedAt) {}

    public record SessionUpdateView(SessionView session, int scheduleVersion) {}

    public record UnscheduledView(String activityType, long activityId, String title, int remainingMinutes,
                                  int scheduledMinutes, String reasonCode, String reason) {}

    public record WarningView(String code, String message) {}

    public record GeneratedScheduleView(long scheduleId, String scheduleName, LocalDate startDate, LocalDate endDate,
                                        String scheduleStatus, int version, List<SessionView> sessions,
                                        List<UnscheduledView> unscheduledActivities, List<WarningView> warnings,
                                        long scheduledMinutes) {}

    // ---------- simulations ----------

    public record PeriodRequest(Integer startMinute, Integer endMinute, Boolean preferred) {}

    public record AvailabilityOverrideRequest(LocalDate availableDate, List<PeriodRequest> periods) {}

    public record DeadlineOverrideRequest(Long taskId, Instant newDeadline) {}

    public record ChangesRequest(List<Long> missedSessionIds, List<AvailabilityOverrideRequest> availabilityOverrides,
                                 List<DeadlineOverrideRequest> deadlineOverrides) {}

    public record CreateScenarioRequest(Long baseScheduleId, Integer baseScheduleVersion, String scenarioName,
                                        String scenarioType, String description, ChangesRequest changes) {}

    public record AcceptScenarioRequest(Integer expectedBaseScheduleVersion, Boolean confirmAcademicChanges) {}

    public record PeriodView(int startMinute, int endMinute, boolean preferred) {}

    public record AvailabilityOverrideView(LocalDate availableDate, List<PeriodView> periods) {}

    public record DeadlineOverrideView(long taskId, Instant newDeadline) {}

    public record ChangesView(List<Long> missedSessionIds, List<AvailabilityOverrideView> availabilityOverrides,
                              List<DeadlineOverrideView> deadlineOverrides) {}

    public record ScenarioView(long scenarioId, long baseScheduleId, int baseScheduleVersion, String scenarioName,
                               String scenarioType, String description, String scenarioStatus, Long acceptedScheduleId,
                               Instant createdAt, Instant acceptedAt, ChangesView changes,
                               boolean requiresAcademicConfirmation) {}

    public record SimulatedSessionView(long simulationSessionId, Long sourceSessionId, Long topicId, Long taskId,
                                       Long recoveryItemId, String activityType, String activityTitle,
                                       Instant proposedStart, Instant proposedEnd, long durationMinutes,
                                       String changeReason) {}

    public record GeneratedScenarioView(long scenarioId, String scenarioStatus, List<SimulatedSessionView> simulatedSessions,
                                        List<UnscheduledView> unscheduledActivities, List<WarningView> warnings) {}

    public record PlanSummaryView(int totalSessions, long scheduledMinutes, int deadlineConflicts,
                                  int unscheduledActivities, long unscheduledMinutes) {}

    public record DifferencesView(int unchangedSessions, int rescheduledSessions, int addedSessions,
                                  int removedSessions, int unscheduledActivities) {}

    public record ChangeView(String changeType, String activityType, long activityId, String title, Long sourceSessionId,
                             Instant originalStart, Instant originalEnd, Instant proposedStart, Instant proposedEnd,
                             String reason) {}

    public record ComparisonView(long scenarioId, String scenarioStatus, boolean applied, Instant generatedAt,
                                 PlanSummaryView original, PlanSummaryView simulated, DifferencesView differences,
                                 List<ChangeView> changes, List<UnscheduledView> unscheduledActivities,
                                 List<String> warnings) {}

    public record AcceptedScenarioView(long scenarioId, String scenarioStatus, long baseScheduleId,
                                       long acceptedScheduleId, Instant acceptedAt) {}
}
