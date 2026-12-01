package com.studyroute.backend.features.routegenerator.algorithm;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** In-memory graph: prerequisite -> dependent topic. */
public final class DirectedGraph {
    private final Map<Long, List<Long>> adjacencyList = new LinkedHashMap<>();
    private final Map<Long, List<Long>> reverseAdjacencyList = new LinkedHashMap<>();
    private final Map<Long, Integer> indegree = new LinkedHashMap<>();
    private final Set<Edge> edges = new HashSet<>();

    private record Edge(long prerequisite, long dependent) {}

    public void addTopic(long topicId) {
        if (adjacencyList.containsKey(topicId)) {
            throw new IllegalArgumentException("Duplicate topic: " + topicId);
        }
        adjacencyList.put(topicId, new ArrayList<>());
        reverseAdjacencyList.put(topicId, new ArrayList<>());
        indegree.put(topicId, 0);
    }

    /** Adds a candidate edge; whole-graph cycle validation is separate. */
    public void addPrerequisite(long prerequisite, long dependent) {
        requireTopic(prerequisite);
        requireTopic(dependent);
        if (prerequisite == dependent) {
            throw new IllegalArgumentException("A topic cannot depend on itself.");
        }
        if (!edges.add(new Edge(prerequisite, dependent))) {
            throw new IllegalArgumentException("Duplicate prerequisite relationship.");
        }
        adjacencyList.get(prerequisite).add(dependent);
        reverseAdjacencyList.get(dependent).add(prerequisite);
        indegree.put(dependent, indegree.get(dependent) + 1);
    }

    public List<Long> getVertices() {
        return List.copyOf(adjacencyList.keySet());
    }

    public List<Long> getDependents(long topicId) {
        requireTopic(topicId);
        return List.copyOf(adjacencyList.get(topicId));
    }

    public List<Long> getPrerequisites(long topicId) {
        requireTopic(topicId);
        return List.copyOf(reverseAdjacencyList.get(topicId));
    }

    public Map<Long, Integer> copyIndegree() {
        return new LinkedHashMap<>(indegree);
    }

    public int getVertexCount() {
        return adjacencyList.size();
    }

    public int getEdgeCount() {
        return edges.size();
    }

    private void requireTopic(long topicId) {
        if (!adjacencyList.containsKey(topicId)) {
            throw new IllegalArgumentException("Unknown topic: " + topicId);
        }
    }
}
