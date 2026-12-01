package com.studyroute.backend.features.debtdetector.algorithm;

import com.studyroute.backend.common.model.TopicPrerequisite;
import com.studyroute.backend.common.model.TopicProgress;
import com.studyroute.backend.common.model.enums.CompletionStatus;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;

import org.springframework.stereotype.Component;

/**
 * Identifies incomplete direct and indirect
 * prerequisites of a recovery activity.
 */
@Component
public class PrerequisiteEligibilityAnalyzer {

    public List<Long> findMissingPrerequisites(
            long studentId,
            long topicId,
            List<TopicPrerequisite> prerequisites,
            List<TopicProgress> progressRecords) {

        if (studentId <= 0 || topicId <= 0) {
            throw new IllegalArgumentException(
                    "Student and topic IDs must be positive");
        }

        Objects.requireNonNull(
                prerequisites, "prerequisites");

        Objects.requireNonNull(
                progressRecords, "progressRecords");

        // Build reverse adjacency list.
        Map<Long, List<Long>> reverseGraph =
                new HashMap<>();

        for (TopicPrerequisite edge : prerequisites) {

            if (edge.studentId() != studentId) {
                continue;
            }

            reverseGraph.computeIfAbsent(
                    edge.dependentTopicId(),
                    key -> new ArrayList<>()
            ).add(edge.prerequisiteTopicId());
        }

        // Identify completed student-owned topics.
        Set<Long> completedTopics = new HashSet<>();

        for (TopicProgress progress : progressRecords) {

            if (progress.studentId() == studentId
                    && progress.completionStatus()
                    == CompletionStatus.COMPLETED) {

                completedTopics.add(progress.topicId());
            }
        }

        Set<Long> visited = new HashSet<>();
        Queue<Long> queue = new ArrayDeque<>();
        List<Long> missing = new ArrayList<>();

        visited.add(topicId);
        queue.offer(topicId);

        // Reverse BFS through all ancestors.
        while (!queue.isEmpty()) {

            long current = queue.poll();

            for (long prerequisite :
                    reverseGraph.getOrDefault(
                            current, List.of())) {

                if (visited.add(prerequisite)) {

                    if (!completedTopics.contains(
                            prerequisite)) {

                        missing.add(prerequisite);
                    }

                    // Continue through completed ancestors too.
                    queue.offer(prerequisite);
                }
            }
        }

        missing.sort(Long::compareTo);

        return List.copyOf(missing);
    }

    public boolean isEligible(
            long studentId,
            long topicId,
            List<TopicPrerequisite> prerequisites,
            List<TopicProgress> progressRecords) {

        return findMissingPrerequisites(
                studentId,
                topicId,
                prerequisites,
                progressRecords
        ).isEmpty();
    }
}