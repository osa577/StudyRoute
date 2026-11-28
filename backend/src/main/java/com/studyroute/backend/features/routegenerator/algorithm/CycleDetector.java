package com.studyroute.backend.features.routegenerator.algorithm;

/** Reuses Kahn's algorithm to detect circular prerequisite relationships. */
public final class CycleDetector {
    private final TopologicalSorter sorter = new TopologicalSorter();

    public boolean hasCycle(DirectedGraph graph) {
        return sorter.sort(graph).hasCycle();
    }
}
