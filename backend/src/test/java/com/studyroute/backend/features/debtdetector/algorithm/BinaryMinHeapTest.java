package com.studyroute.backend.features.debtdetector.algorithm;

import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BinaryMinHeapTest {

    private BinaryMinHeap<Integer> createHeap() {
        return new BinaryMinHeap<>(Comparator.naturalOrder());
    }

    @Test
    void insertsAndReturnsMinimum() {
        var heap = createHeap();

        heap.insert(30);
        heap.insert(10);
        heap.insert(20);

        assertEquals(10, heap.peek());
        assertEquals(3, heap.size());
    }

    @Test
    void extractsInAscendingOrder() {
        var heap = createHeap();

        for (int value : List.of(40, 10, 30, 5, 20)) {
            heap.insert(value);
        }

        for (int expected : List.of(5, 10, 20, 30, 40)) {
            assertEquals(expected, heap.extractMin());
        }

        assertTrue(heap.isEmpty());
    }

    @Test
    void supportsDuplicatePriorities() {
        var heap = createHeap();

        heap.insert(10);
        heap.insert(10);
        heap.insert(5);

        assertEquals(5, heap.extractMin());
        assertEquals(10, heap.extractMin());
        assertEquals(10, heap.extractMin());
    }

    @Test
    void handlesEmptyHeap() {
        var heap = createHeap();

        assertTrue(heap.isEmpty());
        assertEquals(0, heap.size());

        assertThrows(
                NoSuchElementException.class, heap::peek);

        assertThrows(
                NoSuchElementException.class, heap::extractMin);
    }

    @Test
    void handlesSingleElement() {
        var heap = createHeap();

        heap.insert(15);

        assertEquals(15, heap.extractMin());
        assertTrue(heap.isEmpty());
    }

    @Test
    void rejectsNullElements() {
        var heap = createHeap();

        assertThrows(
                NullPointerException.class,
                () -> heap.insert(null));
    }

    @Test
    void buildsHeapFromCollection() {
        var heap = createHeap();

        heap.heapify(List.of(50, 30, 10, 40, 20));

        for (int expected : List.of(10, 20, 30, 40, 50)) {
            assertEquals(expected, heap.extractMin());
        }

        assertTrue(heap.isEmpty());
    }

    @Test
    void handlesLargeHeap() {
        var heap = createHeap();

        for (int i = 1000; i >= 1; i--) {
            heap.insert(i);
        }

        for (int i = 1; i <= 1000; i++) {
            assertEquals(i, heap.extractMin());
        }

        assertTrue(heap.isEmpty());
    }

    @Test
    void supportsCustomComparator() {
        var heap = new BinaryMinHeap<Integer>(
                Comparator.reverseOrder());

        heap.insert(10);
        heap.insert(30);
        heap.insert(20);

        assertEquals(30, heap.extractMin());
        assertEquals(20, heap.extractMin());
        assertEquals(10, heap.extractMin());
    }

    @Test
    void heapifyReplacesExistingElements() {
        var heap = createHeap();

        heap.insert(100);
        heap.insert(200);

        heap.heapify(List.of(3, 1, 2));

        assertEquals(3, heap.size());
        assertEquals(1, heap.extractMin());
        assertEquals(2, heap.extractMin());
        assertEquals(3, heap.extractMin());
        assertTrue(heap.isEmpty());
    }

    @Test
    void peekDoesNotRemoveElement() {
        var heap = createHeap();

        heap.insert(10);
        heap.insert(20);

        assertEquals(10, heap.peek());
        assertEquals(10, heap.peek());
        assertEquals(2, heap.size());
    }
}