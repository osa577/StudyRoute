package com.studyroute.backend.features.routegenerator.algorithm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Determines actual study readiness, including reopened foundational topics. */
public final class EligibilityAnalyzer {
    private final TopologicalSorter sorter = new TopologicalSorter();

    public record Result(List<Long> eligibleTopics,
                         List<Long> blockedTopics,
                         List<Long> inconsistentCompletedTopics) {
        public Result {
            eligibleTopics = List.copyOf(eligibleTopics);
            blockedTopics = List.copyOf(blockedTopics);
            inconsistentCompletedTopics = List.copyOf(inconsistentCompletedTopics);
        }
    }

    /** Missing completion records are treated as incomplete. Expected O(V + E). */
    public Result analyze(DirectedGraph graph, Set<Long> completedTopics) {
        Set<Long> completed = validateProgress(graph, completedTopics);
        TopologicalSorter.Result ordering = sorter.sort(graph);
        if (ordering.hasCycle()) {
            throw new IllegalArgumentException("Circular prerequisite relationships.");
        }

        Map<Long, Boolean> chainSatisfied = new LinkedHashMap<>();
        List<Long> eligible = new ArrayList<>();
        List<Long> blocked = new ArrayList<>();
        List<Long> inconsistent = new ArrayList<>();

        for (long topic : ordering.order()) {
            boolean allSatisfied = true;
            for (long prerequisite : graph.getPrerequisites(topic)) {
                if (!completed.contains(prerequisite) || !chainSatisfied.get(prerequisite)) {
                    allSatisfied = false;
                    break;
                }
            }
            chainSatisfied.put(topic, allSatisfied);
            if (completed.contains(topic)) {
                if (!allSatisfied) {
                    inconsistent.add(topic);
                }
            } else if (allSatisfied) {
                eligible.add(topic);
            } else {
                blocked.add(topic);
            }
        }
        return new Result(eligible, blocked, inconsistent);
    }

    /** Returns all incomplete ancestors of one topic, without duplicates. */
    public List<Long> getMissingPrerequisites(DirectedGraph graph, long topicId,
                                              Set<Long> completedTopics) {
        Set<Long> completed = validateProgress(graph, completedTopics);
        if (sorter.sort(graph).hasCycle()) {
            throw new IllegalArgumentException("Circular prerequisite relationships.");
        }
        List<Long> direct = graph.getPrerequisites(topicId);
        Set<Long> visited = new HashSet<>();
        ArrayDeque<Long> queue = new ArrayDeque<>();
        List<Long> missing = new ArrayList<>();
        visited.add(topicId);
        for (long prerequisite : direct) {
            if (visited.add(prerequisite)) {
                queue.addLast(prerequisite);
            }
        }
        while (!queue.isEmpty()) {
            long current = queue.removeFirst();
            if (!completed.contains(current)) {
                missing.add(current);
            }
            // Traverse even completed ancestors to find reopened foundations.
            for (long prerequisite : graph.getPrerequisites(current)) {
                if (visited.add(prerequisite)) {
                    queue.addLast(prerequisite);
                }
            }
        }
        return List.copyOf(missing);
    }

    private Set<Long> validateProgress(DirectedGraph graph, Set<Long> completedTopics) {
        Objects.requireNonNull(graph, "graph");
        Set<Long> completed = Set.copyOf(completedTopics);
        Set<Long> vertices = new HashSet<>(graph.getVertices());
        if (!vertices.containsAll(completed)) {
            throw new IllegalArgumentException("Completion status references an unknown topic.");
        }
        return completed;
    }
}
