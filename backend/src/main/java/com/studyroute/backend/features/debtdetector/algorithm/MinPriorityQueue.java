package com.studyroute.backend.features.debtdetector.algorithm;

public interface MinPriorityQueue<T> {

    void insert(T item);

    T extractMin();

    T peek();

    int size();

    boolean isEmpty();
}