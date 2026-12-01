package com.studyroute.backend.features.debtdetector.algorithm;

import com.studyroute.backend.common.model.Topic;
import com.studyroute.backend.common.model.TopicPrerequisite;
import com.studyroute.backend.common.model.TopicProgress;

import com.studyroute.backend.features.debtdetector.model.AcademicTask;
import com.studyroute.backend.features.debtdetector.model.DebtAssessment;
import com.studyroute.backend.features.debtdetector.model.PrioritizedDebt;
import com.studyroute.backend.features.debtdetector.model.RecoveryActivity;
import com.studyroute.backend.features.debtdetector.model.RecoveryActivityType;
import com.studyroute.backend.features.debtdetector.model.RecoveryPriority;
import com.studyroute.backend.features.debtdetector.model.RecoveryResult;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Component;

/**
 * Generates prioritized learning debt recovery
 * activities using the custom Binary Min-Heap.
 */
@Component
public class RecoveryPlanGenerator {

    private final LearningDebtDetector debtDetector;

    private final RecoveryPriorityCalculator
            priorityCalculator;

    private final PrerequisiteEligibilityAnalyzer
            eligibilityAnalyzer;

    public RecoveryPlanGenerator(
            LearningDebtDetector debtDetector,
            RecoveryPriorityCalculator priorityCalculator,
            PrerequisiteEligibilityAnalyzer eligibilityAnalyzer) {

        this.debtDetector = Objects.requireNonNull(
                debtDetector);

        this.priorityCalculator = Objects.requireNonNull(
                priorityCalculator);

        this.eligibilityAnalyzer = Objects.requireNonNull(
                eligibilityAnalyzer);
    }

    public RecoveryResult generate(
            long studentId,
            List<Topic> topics,
            List<TopicPrerequisite> prerequisites,
            List<TopicProgress> progressRecords,
            List<AcademicTask> academicTasks,
            Instant now) {

        if (studentId <= 0) {
            throw new IllegalArgumentException(
                    "Student ID must be positive");
        }

        Objects.requireNonNull(topics, "topics");
        Objects.requireNonNull(
                prerequisites, "prerequisites");
        Objects.requireNonNull(
                progressRecords, "progressRecords");
        Objects.requireNonNull(
                academicTasks, "academicTasks");
        Objects.requireNonNull(now, "now");

        Set<Long> ownedTopicIds = new HashSet<>();

        for (Topic topic : topics) {

            if (topic.studentId() == studentId) {
                ownedTopicIds.add(topic.topicId());
            }
        }

        List<TopicPrerequisite> ownedEdges =
                prerequisites.stream()
                        .filter(edge ->
                                edge.studentId() == studentId)
                        .filter(edge ->
                                ownedTopicIds.contains(
                                    edge.prerequisiteTopicId()))
                        .filter(edge ->
                                ownedTopicIds.contains(
                                    edge.dependentTopicId()))
                        .toList();

        List<DebtAssessment> debts =
                debtDetector.detect(
                        studentId,
                        topics,
                        ownedEdges,
                        progressRecords
                );

        // Reuse the custom Binary Min-Heap.
        BinaryMinHeap<PrioritizedDebt> heap =
                new BinaryMinHeap<>(
                        PrioritizedDebt.COMPARATOR);

        for (DebtAssessment debt : debts) {

            RecoveryPriority priority =
                    priorityCalculator.calculate(
                            studentId,
                            debt,
                            academicTasks,
                            ownedTopicIds.size(),
                            now
                    );

            heap.insert(
                    new PrioritizedDebt(debt, priority));
        }

        List<RecoveryActivity> activities =
                new ArrayList<>();

        // Extract activities in priority order.
        while (!heap.isEmpty()) {

            PrioritizedDebt item = heap.extractMin();

            DebtAssessment debt = item.debt();

            RecoveryActivityType activityType =
                    debt.requiresCompletion()
                    ? RecoveryActivityType.COMPLETE_TOPIC
                    : RecoveryActivityType.REVISE_TOPIC;

            int estimatedMinutes =
                    calculateDuration(
                            debt, activityType);

            List<Long> missingPrerequisites =
                    eligibilityAnalyzer
                            .findMissingPrerequisites(
                                    studentId,
                                    debt.topicId(),
                                    ownedEdges,
                                    progressRecords
                            );

            RecoveryActivity activity =
                    new RecoveryActivity(
                            item,
                            activityType,
                            estimatedMinutes,
                            missingPrerequisites
                    );

            activities.add(activity);
        }

        return new RecoveryResult(now, activities);
    }

    private int calculateDuration(
            DebtAssessment debt,
            RecoveryActivityType activityType) {

        if (activityType
                == RecoveryActivityType.COMPLETE_TOPIC) {

            return debt.estimatedMinutes();
        }

        // Initial revision duration policy:
        // half the original learning duration,
        // rounded up to the nearest whole minute.
        return Math.max(
                1,
                (int) Math.ceil(
                        debt.estimatedMinutes() / 2.0));
    }
}