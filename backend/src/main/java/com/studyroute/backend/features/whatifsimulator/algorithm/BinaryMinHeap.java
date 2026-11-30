package com.studyroute.backend.features.whatifsimulator.algorithm;

// INTEGRATION-TODO(Appu heap): delete when SchedulingEngine uses the canonical Debt Detector heap.
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * TEMPORARY array-based binary min-heap used only until the canonical Debt Detector heap is merged.
 * Not a shared component: see {@link MinPriorityQueue}.
 *
 * Invariant: for every index i > 0, compare(items[parent(i)], items[i]) <= 0.
 * insert/extractMin O(log n), peek/size O(1). Java's PriorityQueue is intentionally not used.
 */
public final class BinaryMinHeap<T> implements MinPriorityQueue<T> {
    private final List<T> items = new ArrayList<>();
    private final Comparator<? super T> order;

    public BinaryMinHeap(Comparator<? super T> order) {
        this.order = Objects.requireNonNull(order, "order");
    }

    @Override
    public void insert(T item) {
        Objects.requireNonNull(item, "Heap elements must not be null");
        items.add(item);
        siftUp(items.size() - 1);
    }

    @Override
    public T extractMin() {
        T min = peek();
        T last = items.remove(items.size() - 1);
        if (!items.isEmpty()) {
            items.set(0, last);
            siftDown(0);
        }
        return min;
    }

    @Override
    public T peek() {
        if (items.isEmpty()) throw new NoSuchElementException("Heap is empty");
        return items.get(0);
    }

    @Override
    public int size() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.isEmpty();
    }

    private void siftUp(int index) {
        while (index > 0) {
            int parent = (index - 1) / 2;
            if (order.compare(items.get(index), items.get(parent)) >= 0) return;
            swap(index, parent);
            index = parent;
        }
    }

    private void siftDown(int index) {
        int size = items.size();
        while (true) {
            int left = 2 * index + 1;
            int right = left + 1;
            int smallest = index;
            if (left < size && order.compare(items.get(left), items.get(smallest)) < 0) smallest = left;
            if (right < size && order.compare(items.get(right), items.get(smallest)) < 0) smallest = right;
            if (smallest == index) return;
            swap(index, smallest);
            index = smallest;
        }
    }

    private void swap(int a, int b) {
        T temp = items.get(a);
        items.set(a, items.get(b));
        items.set(b, temp);
    }
}
