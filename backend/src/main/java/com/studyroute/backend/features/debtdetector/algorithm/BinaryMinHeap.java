package com.studyroute.backend.features.debtdetector.algorithm;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.NoSuchElementException;
import java.util.Objects;

public final class BinaryMinHeap<T>
        implements MinPriorityQueue<T> {

    private final ArrayList<T> heap;
    private final Comparator<? super T> comparator;

    public BinaryMinHeap(Comparator<? super T> comparator) {
        this.heap = new ArrayList<>();
        this.comparator = Objects.requireNonNull(comparator);
    }

    @Override
    public void insert(T item) {
        Objects.requireNonNull(item);

        heap.add(item);
        siftUp(heap.size() - 1);
    }

    @Override
    public T peek() {
        if (isEmpty()) {
            throw new NoSuchElementException("Heap is empty");
        }

        return heap.get(0);
    }

    @Override
    public T extractMin() {
        T minimum = peek();
        T last = heap.remove(heap.size() - 1);

        if (!heap.isEmpty()) {
            heap.set(0, last);
            siftDown(0);
        }

        return minimum;
    }

    public void heapify(Collection<? extends T> items) {
        Objects.requireNonNull(items);

        ArrayList<T> replacement = new ArrayList<>(items);

        for (T item : replacement) {
            Objects.requireNonNull(item);
        }

        heap.clear();
        heap.addAll(replacement);

        for (int i = heap.size() / 2 - 1; i >= 0; i--) {
            siftDown(i);
        }
    }

    @Override
    public int size() {
        return heap.size();
    }

    @Override
    public boolean isEmpty() {
        return heap.isEmpty();
    }

    private void siftUp(int index) {
        while (index > 0) {
            int parent = (index - 1) / 2;

            if (comparator.compare(
                    heap.get(index),
                    heap.get(parent)) >= 0) {
                break;
            }

            swap(index, parent);
            index = parent;
        }
    }

    private void siftDown(int index) {
        while (index < heap.size() / 2) {
            int left = 2 * index + 1;
            int right = 2 * index + 2;
            int smallest = left;

            if (right < heap.size()
                    && comparator.compare(
                            heap.get(right),
                            heap.get(left)) < 0) {
                smallest = right;
            }

            if (comparator.compare(
                    heap.get(index),
                    heap.get(smallest)) <= 0) {
                break;
            }

            swap(index, smallest);
            index = smallest;
        }
    }

    private void swap(int first, int second) {
        T temporary = heap.get(first);
        heap.set(first, heap.get(second));
        heap.set(second, temporary);
    }
}