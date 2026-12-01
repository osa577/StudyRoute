package com.studyroute.backend.features.whatifsimulator.algorithm;

// INTEGRATION-TODO(Appu heap): replace with the canonical Debt Detector MinPriorityQueue during final integration.
/**
 * TEMPORARY copy of the agreed priority-queue contract (algorithm-design.md section 38.2).
 *
 * The canonical contract and heap belong to the Debt Detector feature (Appu). They are not on main yet,
 * so the scheduler depends only on this interface. When the canonical heap merges, delete this file and
 * {@link BinaryMinHeap}, and change the imports in {@link SchedulingEngine} to the debtdetector versions.
 */
public interface MinPriorityQueue<T> {

    void insert(T item);

    /** @throws java.util.NoSuchElementException when empty */
    T extractMin();

    /** @throws java.util.NoSuchElementException when empty */
    T peek();

    int size();

    boolean isEmpty();
}
