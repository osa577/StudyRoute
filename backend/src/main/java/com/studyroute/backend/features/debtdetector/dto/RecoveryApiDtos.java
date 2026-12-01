package com.studyroute.backend.features.debtdetector.dto;

import com.studyroute.backend.features.debtdetector.model.*;

import java.time.Instant;
import java.util.List;

public final class RecoveryApiDtos {

    private RecoveryApiDtos() {
    }

    public record AnalyzeRequest(
            List<Long> subjectIds
    ) {
    }

    public record GenerateRequest(
            String planTitle,
            List<Long> subjectIds
    ) {
    }

    public record PlanStatusRequest(
            RecoveryPlanStatus planStatus
    ) {
    }

    public record ItemStatusRequest(
            RecoveryItemStatus recoveryStatus
    ) {
    }

    public record DebtResponse(
            long topicId,
            long subjectId,
            String topicName,
            String completionStatus,
            Integer confidenceLevel,
            List<Long> affectedTopicIds,
            List<String> debtReasons,
            int impactCount,
            int priorityKey,
            PriorityCategory priorityCategory,
            int estimatedMinutes,
            RecoveryActivityType activityType,
            boolean eligible,
            List<Long> missingPrerequisiteIds,
            RecoveryPriority scoring
    ) {

        public static DebtResponse from(
                RecoveryActivity activity) {

            DebtAssessment debt =
                    activity.prioritizedDebt().debt();

            return new DebtResponse(
                    debt.topicId(),
                    debt.subjectId(),
                    debt.topicName(),
                    debt.completionStatus().name(),
                    debt.confidenceLevel(),
                    debt.affectedTopicIds(),
                    debt.reasons().stream()
                            .map(Enum::name).toList(),
                    debt.impactCount(),
                    activity.priorityKey(),
                    activity.priorityCategory(),
                    activity.estimatedMinutes(),
                    activity.activityType(),
                    activity.eligible(),
                    activity.missingPrerequisiteIds(),
                    activity.prioritizedDebt().priority()
            );
        }
    }

    public record AnalysisResponse(
            int totalDebtTopics,
            List<DebtResponse> debtTopics,
            int eligibleCount,
            int blockedCount,
            long totalEstimatedMinutes
    ) {

        public static AnalysisResponse from(
                RecoveryResult result) {

            return new AnalysisResponse(
                    result.totalActivities(),
                    result.activities().stream()
                            .map(DebtResponse::from)
                            .toList(),
                    result.eligibleCount(),
                    result.blockedCount(),
                    result.totalEstimatedMinutes()
            );
        }
    }

    public record ItemResponse(
            long recoveryItemId,
            long recoveryPlanId,
            long topicId,
            String activityTitle,
            String recommendation,
            String debtReason,
            int priorityKey,
            PriorityCategory priorityCategory,
            int estimatedMinutes,
            RecoveryItemStatus recoveryStatus,
            Instant completedAt,
            boolean eligible,
            List<Long> missingPrerequisiteIds
    ) {

        public static ItemResponse from(
                RecoveryItem item,
                List<Long> missing) {

            return new ItemResponse(
                    item.recoveryItemId(),
                    item.recoveryPlanId(),
                    item.topicId(),
                    item.activityTitle(),
                    item.recommendation(),
                    item.debtReason(),
                    item.priorityKey(),
                    item.priorityCategory(),
                    item.estimatedMinutes(),
                    item.recoveryStatus(),
                    item.completedAt(),
                    missing.isEmpty(),
                    List.copyOf(missing)
            );
        }
    }

    public record PlanSummary(
            long recoveryPlanId,
            String planTitle,
            RecoveryPlanStatus planStatus,
            Instant generatedAt,
            Instant updatedAt
    ) {

        public static PlanSummary from(RecoveryPlan plan) {

            return new PlanSummary(
                    plan.recoveryPlanId(),
                    plan.planTitle(),
                    plan.planStatus(),
                    plan.generatedAt(),
                    plan.updatedAt());
        }
    }

    public record PlanResponse(
            long recoveryPlanId,
            String planTitle,
            RecoveryPlanStatus planStatus,
            Instant generatedAt,
            Instant updatedAt,
            long totalEstimatedMinutes,
            long completedCount,
            List<ItemResponse> items
    ) {
    }

    public record ImpactResponse(
            long topicId,
            List<Long> affectedTopicIds,
            int impactCount
    ) {
    }
}