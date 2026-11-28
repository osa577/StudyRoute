package com.studyroute.backend.features.routegenerator.algorithm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Deterministic stress and correctness tests; no database or Spring context required. */
class RouteGeneratorAdvancedAlgorithmsTest {
    private final GraphBuilder builder = new GraphBuilder();
    private final TopologicalSorter sorter = new TopologicalSorter();
    private final EligibilityAnalyzer analyzer = new EligibilityAnalyzer();
    private final LearningRouteGenerator generator = new LearningRouteGenerator();

    private GraphBuilder.Prerequisite edge(long from, long to) {
        return new GraphBuilder.Prerequisite(from, to);
    }

    private List<Long> ids(int size) {
        return LongStream.rangeClosed(1, size).boxed().toList();
    }

    private List<GraphBuilder.Prerequisite> chain(int size) {
        var edges = new ArrayList<GraphBuilder.Prerequisite>();
        for (long i = 1; i < size; i++) edges.add(edge(i, i + 1));
        return edges;
    }

    private void assertValidOrder(List<Long> vertices,
                                  List<GraphBuilder.Prerequisite> edges,
                                  List<Long> order) {
        assertEquals(vertices.size(), order.size());
        assertEquals(new HashSet<>(vertices), new HashSet<>(order));
        Map<Long, Integer> position = new HashMap<>();
        for (int i = 0; i < order.size(); i++) position.put(order.get(i), i);
        for (var e : edges) {
            assertTrue(position.get(e.prerequisiteTopicId()) < position.get(e.dependentTopicId()));
        }
    }

    @Test
    void handlesTenThousandTopicChain() {
        var vertices = ids(10_000);
        var edges = chain(10_000);
        var graph = builder.build(vertices, edges);
        var result = sorter.sort(graph);
        assertFalse(result.hasCycle());
        assertEquals(vertices, result.order());
        assertEquals(9_999, graph.getEdgeCount());
        var readiness = analyzer.analyze(graph, Set.of());
        assertEquals(List.of(1L), readiness.eligibleTopics());
        assertEquals(9_999, readiness.blockedTopics().size());
        var missing = analyzer.getMissingPrerequisites(graph, 10_000, Set.of());
        assertEquals(9_999, missing.size());
        assertEquals(new HashSet<>(vertices.subList(0, 9_999)), new HashSet<>(missing));
    }

    @Test
    void handlesDenseAcyclicGraph() {
        int size = 400;
        var vertices = ids(size);
        var edges = new ArrayList<GraphBuilder.Prerequisite>();
        for (long i = 1; i <= size; i++) {
            for (long j = i + 1; j <= size; j++) edges.add(edge(i, j));
        }
        var graph = builder.build(vertices, edges);
        assertEquals(79_800, graph.getEdgeCount());
        var result = sorter.sort(graph);
        assertFalse(result.hasCycle());
        assertValidOrder(vertices, edges, result.order());
        assertEquals(vertices, result.order());
    }

    @Test
    void respectsEveryEdgeInSeededRandomGraphs() {
        Random random = new Random(20261128L);
        for (int trial = 0; trial < 30; trial++) {
            var vertices = new ArrayList<>(ids(160));
            Collections.shuffle(vertices, random);
            var edges = new ArrayList<GraphBuilder.Prerequisite>();
            // Only forward edges in this hidden random order: guaranteed DAG.
            for (int i = 0; i < vertices.size(); i++) {
                for (int j = i + 1; j < vertices.size(); j++) {
                    if (random.nextDouble() < 0.05) edges.add(edge(vertices.get(i), vertices.get(j)));
                }
            }
            var insertionOrder = new ArrayList<>(vertices);
            Collections.shuffle(insertionOrder, random);
            Collections.shuffle(edges, random);
            var graph = builder.build(insertionOrder, edges);
            var result = sorter.sort(graph);
            assertFalse(result.hasCycle());
            assertValidOrder(vertices, edges, result.order());
        }
    }

    @Test
    void rejectsLargeCycleEvenWithIndependentComponent() {
        var edges = chain(10_000);
        edges.add(edge(10_000, 1));
        edges.add(edge(10_001, 10_002));
        var vertices = ids(10_002);
        var graph = builder.build(vertices, edges);
        var result = sorter.sort(graph);
        assertTrue(result.hasCycle());
        assertEquals(List.of(10_001L, 10_002L), result.order());
        var topics = vertices.stream().map(id -> new LearningRouteGenerator.Topic(id, 1)).toList();
        assertThrows(IllegalArgumentException.class,
                () -> generator.generate(topics, edges, Set.of(), Set.of(), false));
    }

    @Test
    void handlesDisconnectedComponentsAndIsolatedTopics() {
        var vertices = ids(1_000);
        var edges = new ArrayList<GraphBuilder.Prerequisite>();
        var roots = new HashSet<Long>();
        for (long i = 1; i <= 900; i += 3) {
            roots.add(i);
            edges.add(edge(i, i + 1));
            edges.add(edge(i + 1, i + 2));
        }
        roots.addAll(vertices.subList(900, 1_000));
        var graph = builder.build(vertices, edges);
        var result = sorter.sort(graph);
        assertFalse(result.hasCycle());
        assertValidOrder(vertices, edges, result.order());
        var readiness = analyzer.analyze(graph, Set.of());
        assertEquals(roots, new HashSet<>(readiness.eligibleTopics()));
        assertEquals(600, readiness.blockedTopics().size());
    }

    @Test
    void includesDeepCrossSubjectAncestorsButExcludesUnrelatedTopics() {
        int size = 3_000;
        var topics = new ArrayList<LearningRouteGenerator.Topic>();
        for (long id = 1; id <= size; id++) {
            topics.add(new LearningRouteGenerator.Topic(id, id == size ? 3 : (id % 2 == 0 ? 2 : 1)));
        }
        topics.add(new LearningRouteGenerator.Topic(3_001, 1));
        var result = generator.generate(topics, chain(size), Set.of(1L), Set.of(3L), false);
        assertEquals(ids(size).subList(1, size), result.learningRoute());
        assertEquals(List.of(2L), result.eligibleTopics());
        assertEquals(size - 2, result.blockedTopics().size());
        assertFalse(result.learningRoute().contains(3_001L));
    }

    @Test
    void propagatesReopenedFoundationThroughDeepCompletedChain() {
        int size = 2_000;
        var vertices = ids(size);
        var graph = builder.build(vertices, chain(size));
        Set<Long> completed = new HashSet<>(vertices.subList(1, size - 1));
        var result = analyzer.analyze(graph, completed);
        assertEquals(List.of(1L), result.eligibleTopics());
        assertEquals(List.of((long) size), result.blockedTopics());
        assertEquals(size - 2, result.inconsistentCompletedTopics().size());
        assertEquals(List.of(1L), analyzer.getMissingPrerequisites(graph, size, completed));
        completed.add(1L);
        var recovered = analyzer.analyze(graph, completed);
        assertEquals(List.of((long) size), recovered.eligibleTopics());
        assertTrue(recovered.inconsistentCompletedTopics().isEmpty());
        assertTrue(recovered.blockedTopics().isEmpty());
    }
}
