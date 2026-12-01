package com.studyroute.backend.features.debtdetector.algorithm;

import com.studyroute.backend.features.debtdetector.model.AcademicTask;
import com.studyroute.backend.features.debtdetector.model.DebtAssessment;
import com.studyroute.backend.features.debtdetector.model.RecoveryPriority;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Component;

/**
 * Calculates weighted recovery priorities
 * for detected learning debt.
 */
@Component
public class RecoveryPriorityCalculator {

    public static final double URGENCY_WEIGHT = 0.35;
    public static final double IMPORTANCE_WEIGHT = 0.25;
    public static final double IMPACT_WEIGHT = 0.25;
    public static final double CONFIDENCE_WEIGHT = 0.15;

    public static final double DEADLINE_HORIZON_DAYS = 14.0;

    public RecoveryPriority calculate(
            long studentId,
            DebtAssessment debt,
            List<AcademicTask> academicTasks,
            int totalTopics,
            Instant now) {

        if (studentId <= 0) {
            throw new IllegalArgumentException(
                    "Student ID must be positive");
        }

        Objects.requireNonNull(debt, "debt");
        Objects.requireNonNull(
                academicTasks, "academicTasks");
        Objects.requireNonNull(now, "now");

        if (totalTopics <= 0) {
            throw new IllegalArgumentException(
                    "Total topics must be positive");
        }

        if (debt.impactCount() > totalTopics - 1) {
            throw new IllegalArgumentException(
                    "Dependency impact exceeds available topics");
        }

        // Include the debt topic and all affected topics.
        Set<Long> relatedTopicIds = new HashSet<>(
                debt.affectedTopicIds());

        relatedTopicIds.add(debt.topicId());

        // Include only active, student-owned related tasks.
        List<AcademicTask> relatedTasks =
                academicTasks.stream()
                        .filter(task ->
                                task.studentId() == studentId)
                        .filter(AcademicTask::isActive)
                        .filter(task ->
                                task.topicId() != null)
                        .filter(task ->
                                relatedTopicIds.contains(
                                        task.topicId()))
                        .toList();

        // Find the earliest applicable deadline.
        Instant earliestDeadline =
                relatedTasks.stream()
                        .map(AcademicTask::deadline)
                        .filter(Objects::nonNull)
                        .min(Comparator.naturalOrder())
                        .orElse(null);

        double urgencyScore =
                calculateUrgency(earliestDeadline, now);

        // Priority level 1 is highest and 5 is lowest.
        double importanceScore =
                relatedTasks.stream()
                        .mapToInt(AcademicTask::priorityLevel)
                        .min()
                        .stream()
                        .mapToDouble(priority ->
                                calculateImportance(priority))
                        .findFirst()
                        .orElse(0.5);

        double impactScore =
                (double) debt.impactCount()
                / Math.max(totalTopics - 1, 1);

        // Preserve unknown confidence as null.
        Double confidenceDeficit =
                debt.confidenceLevel() == null
                ? null
                : (100.0 - debt.confidenceLevel()) / 100.0;

        double weightedScore =
                urgencyScore * URGENCY_WEIGHT
                + importanceScore * IMPORTANCE_WEIGHT
                + impactScore * IMPACT_WEIGHT;

        if (confidenceDeficit != null) {

            weightedScore +=
                    confidenceDeficit * CONFIDENCE_WEIGHT;

        } else {

            // Normalize remaining weights.
            weightedScore /=
                    URGENCY_WEIGHT
                    + IMPORTANCE_WEIGHT
                    + IMPACT_WEIGHT;
        }

        // Protect against floating-point rounding.
        weightedScore = Math.max(
                0.0, Math.min(1.0, weightedScore));

        int priorityKey = (int) Math.round(
                1000.0 * (1.0 - weightedScore));

        return new RecoveryPriority(
                urgencyScore,
                importanceScore,
                impactScore,
                confidenceDeficit,
                weightedScore,
                priorityKey,
                earliestDeadline
        );
    }

    /**
     * Calculates deadline urgency between zero and one.
     */
    public double calculateUrgency(
            Instant deadline,
            Instant now) {

        Objects.requireNonNull(now, "now");

        if (deadline == null) {
            return 0.0;
        }

        if (!deadline.isAfter(now)) {
            return 1.0;
        }

        double daysUntilDeadline =
                Duration.between(now, deadline)
                        .toSeconds() / 86400.0;

        double boundedDays = Math.min(
                daysUntilDeadline,
                DEADLINE_HORIZON_DAYS);

        return 1.0
                - boundedDays / DEADLINE_HORIZON_DAYS;
    }

    /**
     * Converts task priority levels into normalized
     * academic importance scores.
     */
    public double calculateImportance(int priorityLevel) {

        if (priorityLevel < 1 || priorityLevel > 5) {
            throw new IllegalArgumentException(
                    "Priority level must be between 1 and 5");
        }

        return (5.0 - priorityLevel) / 4.0;
    }
}