package com.studyroute.backend.features.routegenerator.algorithm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;

/** Kahn's algorithm: O(V + E) expected time with hash-based graph storage. */
public final class TopologicalSorter {
    /** For a cyclic graph, order is only the processed prefix, not a valid route. */
    public record Result(List<Long> order, boolean hasCycle) {
        public Result {
            order = List.copyOf(order);
        }

        public int processedCount() {
            return order.size();
        }
    }

    public Result sort(DirectedGraph graph) {
        Objects.requireNonNull(graph, "graph");
        Map<Long, Integer> workingIndegree = graph.copyIndegree();
        Queue<Long> queue = new ArrayDeque<>();
        List<Long> order = new ArrayList<>();

        for (long vertex : graph.getVertices()) {
            if (workingIndegree.get(vertex) == 0) {
                queue.add(vertex);
            }
        }

        while (!queue.isEmpty()) {
            long current = queue.remove();
            order.add(current);
            for (long dependent : graph.getDependents(current)) {
                int remaining = workingIndegree.get(dependent) - 1;
                workingIndegree.put(dependent, remaining);
                if (remaining == 0) {
                    queue.add(dependent);
                }
            }
        }

        return new Result(order, order.size() != graph.getVertexCount());
    }
}
