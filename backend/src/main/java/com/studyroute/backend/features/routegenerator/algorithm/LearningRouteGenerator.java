package com.studyroute.backend.features.routegenerator.algorithm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Generates a future learning order and separately reports actual readiness. */
public final class LearningRouteGenerator {
    private final GraphBuilder builder = new GraphBuilder();
    private final TopologicalSorter sorter = new TopologicalSorter();
    private final EligibilityAnalyzer analyzer = new EligibilityAnalyzer();

    /** Minimal algorithm input, independent of database and shared domain models. */
    public record Topic(long topicId, long subjectId) {}

    public record Result(List<Long> learningRoute,
                         List<Long> eligibleTopics,
                         List<Long> blockedTopics,
                         List<Long> inconsistentCompletedTopics) {
        public Result {
            learningRoute = List.copyOf(learningRoute);
            eligibleTopics = List.copyOf(eligibleTopics);
            blockedTopics = List.copyOf(blockedTopics);
            inconsistentCompletedTopics = List.copyOf(inconsistentCompletedTopics);
        }
    }

    /**
     * Empty selectedSubjects means all subjects. Prerequisite ancestors are
     * always included in the scope, even if they belong to other subjects.
     * Completed topics remain in validation; only the displayed route is filtered.
     * Invalid input or a cyclic graph is rejected rather than returning a partial route.
     */
    public Result generate(Collection<Topic> topics,
                           Collection<GraphBuilder.Prerequisite> prerequisites,
                           Set<Long> completedTopics,
                           Set<Long> selectedSubjects,
                           boolean includeCompleted) {
        Objects.requireNonNull(topics, "topics");
        Set<Long> completed = Set.copyOf(completedTopics);
        Set<Long> subjects = Set.copyOf(selectedSubjects);
        Map<Long, Long> subjectByTopic = new LinkedHashMap<>();
        for (Topic topic : topics) {
            Objects.requireNonNull(topic, "topic");
            if (subjectByTopic.putIfAbsent(topic.topicId(), topic.subjectId()) != null) {
                throw new IllegalArgumentException("Duplicate topic: " + topic.topicId());
            }
        }
        DirectedGraph graph = builder.build(subjectByTopic.keySet(), prerequisites);
        TopologicalSorter.Result ordering = sorter.sort(graph);
        if (ordering.hasCycle()) {
            throw new IllegalArgumentException("Circular prerequisite relationships.");
        }
        EligibilityAnalyzer.Result eligibility = analyzer.analyze(graph, completed);

        Set<Long> scope = new HashSet<>();
        ArrayDeque<Long> pending = new ArrayDeque<>();
        for (Map.Entry<Long, Long> topic : subjectByTopic.entrySet()) {
            if (subjects.isEmpty() || subjects.contains(topic.getValue())) {
                if (scope.add(topic.getKey())) {
                    pending.addLast(topic.getKey());
                }
            }
        }
        // Reverse traversal: add every required ancestor once.
        while (!pending.isEmpty()) {
            for (long prerequisite : graph.getPrerequisites(pending.removeFirst())) {
                if (scope.add(prerequisite)) {
                    pending.addLast(prerequisite);
                }
            }
        }

        List<Long> route = new ArrayList<>();
        for (long topic : ordering.order()) {
            if (scope.contains(topic) && (includeCompleted || !completed.contains(topic))) {
                route.add(topic);
            }
        }
        return new Result(route,
                inScope(eligibility.eligibleTopics(), scope),
                inScope(eligibility.blockedTopics(), scope),
                inScope(eligibility.inconsistentCompletedTopics(), scope));
    }

    private static List<Long> inScope(List<Long> topics, Set<Long> scope) {
        List<Long> result = new ArrayList<>();
        for (long topic : topics) {
            if (scope.contains(topic)) {
                result.add(topic);
            }
        }
        return result;
    }
}
