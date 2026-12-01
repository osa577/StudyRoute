package com.studyroute.backend.features.debtdetector.algorithm;

import com.studyroute.backend.common.model.TopicPrerequisite;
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
 * Calculates downstream dependency impact using
 * Breadth-First Search (BFS).
 */
@Component
public class DependencyImpactAnalyzer {

    /**
     * Returns all unique dependent topics reachable
     * from the specified prerequisite topic.
     */
    public List<Long> findAffectedTopics(
            long studentId,
            long topicId,
            List<TopicPrerequisite> prerequisites) {

        if (studentId <= 0 || topicId <= 0) {
            throw new IllegalArgumentException(
                    "Student and topic IDs must be positive");
        }

        Objects.requireNonNull(
                prerequisites, "prerequisites");

        Map<Long, List<Long>> adjacencyList =
                new HashMap<>();

        for (TopicPrerequisite edge : prerequisites) {

            // Prevent cross-student graph traversal.
            if (edge.studentId() != studentId) {
                continue;
            }

            adjacencyList
                    .computeIfAbsent(
                            edge.prerequisiteTopicId(),
                            key -> new ArrayList<>())
                    .add(edge.dependentTopicId());
        }

        Set<Long> visited = new HashSet<>();
        Queue<Long> queue = new ArrayDeque<>();
        List<Long> affectedTopics = new ArrayList<>();

        // Exclude the starting topic from its own impact.
        visited.add(topicId);
        queue.offer(topicId);

        while (!queue.isEmpty()) {

            long currentTopic = queue.poll();

            List<Long> dependents =
                    adjacencyList.getOrDefault(
                            currentTopic, List.of());

            for (long dependentTopic : dependents) {

                // Add each topic only once.
                if (visited.add(dependentTopic)) {

                    affectedTopics.add(dependentTopic);
                    queue.offer(dependentTopic);
                }
            }
        }

        return List.copyOf(affectedTopics);
    }

    /**
     * Returns the number of unique affected topics.
     */
    public int calculateImpact(
            long studentId,
            long topicId,
            List<TopicPrerequisite> prerequisites) {

        return findAffectedTopics(
                studentId,
                topicId,
                prerequisites
        ).size();
    }
}