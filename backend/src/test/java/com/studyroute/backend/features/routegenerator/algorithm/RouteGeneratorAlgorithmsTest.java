package com.studyroute.backend.features.routegenerator.algorithm;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/** Independent tests: no Spring context, database, or HTTP connection. */
class RouteGeneratorAlgorithmsTest {
    private final GraphBuilder builder = new GraphBuilder();
    private final TopologicalSorter sorter = new TopologicalSorter();
    private final CycleDetector detector = new CycleDetector();
    private final EligibilityAnalyzer analyzer = new EligibilityAnalyzer();
    private final LearningRouteGenerator generator = new LearningRouteGenerator();

    private GraphBuilder.Prerequisite edge(long from, long to) {
        return new GraphBuilder.Prerequisite(from, to);
    }

    // Fictional diamond graph: 1 -> 2, 1 -> 3, 2 -> 4, 3 -> 4.
    private List<GraphBuilder.Prerequisite> edges() {
        return List.of(edge(1, 2), edge(1, 3), edge(2, 4), edge(3, 4));
    }

    private DirectedGraph diamond() {
        return builder.build(List.of(1L, 2L, 3L, 4L), edges());
    }

    private List<LearningRouteGenerator.Topic> topics() {
        return List.of(new LearningRouteGenerator.Topic(1, 10),
                new LearningRouteGenerator.Topic(2, 10),
                new LearningRouteGenerator.Topic(3, 20),
                new LearningRouteGenerator.Topic(4, 20),
                new LearningRouteGenerator.Topic(5, 30));
    }

    @Test void storesForwardAndReverseEdges() {
        var graph = diamond();
        assertEquals(4, graph.getVertexCount());
        assertEquals(4, graph.getEdgeCount());
        assertEquals(List.of(2L, 3L), graph.getDependents(1));
        assertEquals(List.of(2L, 3L), graph.getPrerequisites(4));
        assertEquals(Map.of(1L, 0, 2L, 1, 3L, 1, 4L, 2), graph.copyIndegree());
    }

    @Test void rejectsDuplicateTopics() {
        assertThrows(IllegalArgumentException.class, () -> builder.build(List.of(1L, 1L), List.of()));
    }

    @Test void rejectsDuplicateEdges() {
        assertThrows(IllegalArgumentException.class, () -> builder.build(List.of(1L, 2L), List.of(edge(1, 2), edge(1, 2))));
    }

    @Test void rejectsSelfLoops() {
        assertThrows(IllegalArgumentException.class, () -> builder.build(List.of(1L), List.of(edge(1, 1))));
    }

    @Test void rejectsUnknownEndpoints() {
        assertThrows(IllegalArgumentException.class, () -> builder.build(List.of(1L), List.of(edge(1, 99))));
        assertThrows(IllegalArgumentException.class, () -> builder.build(List.of(1L), List.of(edge(99, 1))));
    }

    @Test void protectsGraphCollections() {
        var graph = diamond();
        assertThrows(UnsupportedOperationException.class, () -> graph.getDependents(1).add(99L));
        assertThrows(UnsupportedOperationException.class, () -> graph.getPrerequisites(4).clear());
        graph.copyIndegree().clear();
        assertEquals(4, graph.copyIndegree().size());
    }

    @Test void topologicalOrderSatisfiesEveryEdge() {
        var result = sorter.sort(diamond());
        assertFalse(result.hasCycle());
        assertEquals(4, result.processedCount());
        assertEquals(Set.of(1L, 2L, 3L, 4L), Set.copyOf(result.order()));
        for (var edge : edges()) {
            assertTrue(result.order().indexOf(edge.prerequisiteTopicId()) < result.order().indexOf(edge.dependentTopicId()));
        }
    }

    @Test void sortingPreservesIndegreeAndIsRepeatable() {
        var graph = diamond();
        var before = graph.copyIndegree();
        assertEquals(sorter.sort(graph), sorter.sort(graph));
        assertEquals(before, graph.copyIndegree());
        assertFalse(detector.hasCycle(graph));
    }

    @Test void detectsCycleEvenWithIsolatedTopic() {
        var graph = builder.build(List.of(1L, 2L, 3L, 4L), List.of(edge(1, 2), edge(2, 3), edge(3, 1)));
        assertTrue(detector.hasCycle(graph));
        var result = sorter.sort(graph);
        assertTrue(result.hasCycle());
        assertEquals(List.of(4L), result.order());
    }

    @Test void handlesEmptyAndIsolatedGraphs() {
        var empty = sorter.sort(builder.build(List.of(), List.of()));
        assertFalse(empty.hasCycle());
        assertTrue(empty.order().isEmpty());
        var isolated = sorter.sort(builder.build(List.of(7L, 8L), List.of()));
        assertEquals(List.of(7L, 8L), isolated.order());
        assertFalse(isolated.hasCycle());
    }

    @Test void requiresAllPrerequisites() {
        var result = analyzer.analyze(diamond(), Set.of(1L, 2L));
        assertEquals(List.of(3L), result.eligibleTopics());
        assertEquals(List.of(4L), result.blockedTopics());
        assertTrue(result.inconsistentCompletedTopics().isEmpty());
        assertEquals(List.of(3L), analyzer.getMissingPrerequisites(diamond(), 4, Set.of(1L, 2L)));
    }

    @Test void reopeningFoundationFlagsInconsistency() {
        var result = analyzer.analyze(diamond(), Set.of(2L, 3L));
        assertEquals(List.of(1L), result.eligibleTopics());
        assertEquals(List.of(4L), result.blockedTopics());
        assertEquals(List.of(2L, 3L), result.inconsistentCompletedTopics());
        assertEquals(List.of(1L), analyzer.getMissingPrerequisites(diamond(), 4, Set.of(2L, 3L)));
    }

    @Test void missingAncestorsAreNotDuplicated() {
        var missing = analyzer.getMissingPrerequisites(diamond(), 4, Set.of());
        assertEquals(3, missing.size());
        assertEquals(Set.of(1L, 2L, 3L), Set.copyOf(missing));
    }

    @Test void rejectsUnknownProgress() {
        assertThrows(IllegalArgumentException.class, () -> analyzer.analyze(diamond(), Set.of(99L)));
    }

    @Test void remainingRouteExcludesCompletedTopics() {
        var result = generator.generate(topics(), edges(), Set.of(1L, 2L), Set.of(), false);
        assertEquals(Set.of(3L, 4L, 5L), Set.copyOf(result.learningRoute()));
        assertTrue(result.learningRoute().indexOf(3L) < result.learningRoute().indexOf(4L));
        assertEquals(Set.of(3L, 5L), Set.copyOf(result.eligibleTopics()));
        assertEquals(List.of(4L), result.blockedTopics());
    }

    @Test void selectedSubjectIncludesCrossSubjectAncestors() {
        var result = generator.generate(topics(), edges(), Set.of(), Set.of(20L), false);
        assertEquals(List.of(1L, 2L, 3L, 4L), result.learningRoute());
        assertEquals(List.of(1L), result.eligibleTopics());
        assertFalse(result.learningRoute().contains(5L));
    }

    @Test void recalculatesRouteAfterProgressChanges() {
        var before = generator.generate(topics(), edges(), Set.of(1L), Set.of(20L), false);
        var after = generator.generate(topics(), edges(), Set.of(1L, 2L, 3L), Set.of(20L), false);
        assertEquals(List.of(2L, 3L), before.eligibleTopics());
        assertEquals(List.of(4L), after.eligibleTopics());
        assertEquals(List.of(4L), after.learningRoute());
        assertTrue(after.blockedTopics().isEmpty());
    }

    @Test void optionallyIncludesCompletedTopicsInRoute() {
        var result = generator.generate(topics(), edges(), Set.of(1L, 2L), Set.of(20L), true);
        assertEquals(List.of(1L, 2L, 3L, 4L), result.learningRoute());
        assertEquals(List.of(3L), result.eligibleTopics());
    }

    @Test void refusesToGenerateRouteForCyclicGraph() {
        assertThrows(IllegalArgumentException.class, () -> generator.generate(topics(), List.of(edge(1, 2), edge(2, 1)), Set.of(), Set.of(), false));
    }

    @Test void allCompletedAndEmptyDataProduceEmptyRemainingRoutes() {
        var done = generator.generate(topics(), edges(), Set.of(1L, 2L, 3L, 4L, 5L), Set.of(), false);
        assertTrue(done.learningRoute().isEmpty());
        assertTrue(done.eligibleTopics().isEmpty());
        assertTrue(done.blockedTopics().isEmpty());
        var empty = generator.generate(List.of(), List.of(), Set.of(), Set.of(), false);
        assertTrue(empty.learningRoute().isEmpty());
        assertTrue(empty.eligibleTopics().isEmpty());
    }
}
