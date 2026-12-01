package com.studyroute.backend.features.debtdetector.algorithm;

import com.studyroute.backend.common.model.Topic;
import com.studyroute.backend.common.model.TopicPrerequisite;
import com.studyroute.backend.common.model.TopicProgress;
import com.studyroute.backend.common.model.enums.CompletionStatus;
import com.studyroute.backend.features.debtdetector.model.DebtAssessment;
import com.studyroute.backend.features.debtdetector.model.DebtReason;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Component;

/**
 * Detects incomplete foundational learning
 * and low-confidence foundational topics.
 */
@Component
public class LearningDebtDetector {

    public static final int LOW_CONFIDENCE_THRESHOLD = 60;

    private final DependencyImpactAnalyzer impactAnalyzer;

    public LearningDebtDetector(
            DependencyImpactAnalyzer impactAnalyzer) {

        this.impactAnalyzer = Objects.requireNonNull(
                impactAnalyzer, "impactAnalyzer");
    }

    public List<DebtAssessment> detect(
            long studentId,
            List<Topic> topics,
            List<TopicPrerequisite> prerequisites,
            List<TopicProgress> progressRecords) {

        if (studentId <= 0) {
            throw new IllegalArgumentException(
                    "Student ID must be positive");
        }

        Objects.requireNonNull(topics, "topics");
        Objects.requireNonNull(
                prerequisites, "prerequisites");
        Objects.requireNonNull(
                progressRecords, "progressRecords");

        // Identify topics owned by this student.
        Set<Long> ownedTopicIds = new HashSet<>();

        for (Topic topic : topics) {
            if (topic.studentId() == studentId) {
                ownedTopicIds.add(topic.topicId());
            }
        }

        // Retain only valid student-owned edges.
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

        // Identify foundational topics.
        Set<Long> foundationalTopicIds = new HashSet<>();

        for (TopicPrerequisite edge : ownedEdges) {
            foundationalTopicIds.add(
                    edge.prerequisiteTopicId());
        }

        // Index stored progress for efficient lookup.
        Map<Long, TopicProgress> progressByTopic =
                new HashMap<>();

        for (TopicProgress progress : progressRecords) {

            if (progress.studentId() == studentId
                    && ownedTopicIds.contains(
                            progress.topicId())) {

                progressByTopic.put(
                        progress.topicId(), progress);
            }
        }

        List<DebtAssessment> assessments =
                new ArrayList<>();

        Set<Long> processedTopics = new HashSet<>();

        for (Topic topic : topics) {

            if (topic.studentId() != studentId) {
                continue;
            }

            if (!processedTopics.add(topic.topicId())) {
                continue;
            }

            // Isolated topics are not foundational debt.
            if (!foundationalTopicIds.contains(
                    topic.topicId())) {
                continue;
            }

            TopicProgress progress =
                    progressByTopic.get(topic.topicId());

            // Missing progress means NOT_STARTED.
            CompletionStatus status =
                    progress == null
                    ? CompletionStatus.NOT_STARTED
                    : progress.completionStatus();

            // Unknown confidence remains null.
            Integer confidence =
                    progress == null
                    ? null
                    : progress.confidenceLevel();

            boolean incomplete =
                    status != CompletionStatus.COMPLETED;

            boolean lowConfidence =
                    confidence != null
                    && confidence < LOW_CONFIDENCE_THRESHOLD;

            if (!incomplete && !lowConfidence) {
                continue;
            }

            List<DebtReason> reasons = new ArrayList<>();

            if (incomplete) {
                reasons.add(
                        DebtReason.INCOMPLETE_FOUNDATION);
            }

            if (lowConfidence) {
                reasons.add(DebtReason.LOW_CONFIDENCE);
            }

            // Reuse the existing BFS impact algorithm.
            List<Long> affectedTopics =
                    impactAnalyzer.findAffectedTopics(
                            studentId,
                            topic.topicId(),
                            ownedEdges);

            if (affectedTopics.isEmpty()) {
                continue;
            }

            DebtAssessment assessment =
                    new DebtAssessment(
                            topic.topicId(),
                            topic.subjectId(),
                            topic.topicName(),
                            topic.estimatedMinutes(),
                            status,
                            confidence,
                            reasons,
                            affectedTopics
                    );

            assessments.add(assessment);
        }

        // Stable output order.
        // Recovery priority sorting is implemented separately.
        assessments.sort(
                Comparator.comparingLong(
                        DebtAssessment::topicId));

        return List.copyOf(assessments);
    }
}