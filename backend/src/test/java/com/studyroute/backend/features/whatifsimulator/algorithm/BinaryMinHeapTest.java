package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BinaryMinHeapTest {

    @Test void extractsInAscendingOrder() {
        BinaryMinHeap<Integer> heap = new BinaryMinHeap<>(Comparator.naturalOrder());
        Random random = new Random(42);
        List<Integer> values = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            int value = random.nextInt(1000);
            values.add(value);
            heap.insert(value);
        }
        values.sort(Comparator.naturalOrder());
        assertEquals(200, heap.size());
        for (int expected : values) {
            assertEquals(expected, heap.peek().intValue());
            assertEquals(expected, heap.extractMin().intValue());
        }
        assertTrue(heap.isEmpty());
    }

    @Test void emptyHeapThrows() {
        BinaryMinHeap<Integer> heap = new BinaryMinHeap<>(Comparator.naturalOrder());
        assertThrows(NoSuchElementException.class, heap::peek);
        assertThrows(NoSuchElementException.class, heap::extractMin);
    }

    @Test void nullElementsAreRejected() {
        BinaryMinHeap<Integer> heap = new BinaryMinHeap<>(Comparator.naturalOrder());
        assertThrows(NullPointerException.class, () -> heap.insert(null));
    }

    @Test void singleElementAndDuplicates() {
        BinaryMinHeap<Integer> heap = new BinaryMinHeap<>(Comparator.naturalOrder());
        heap.insert(5);
        heap.insert(5);
        heap.insert(1);
        assertEquals(1, heap.extractMin().intValue());
        assertEquals(5, heap.extractMin().intValue());
        assertEquals(5, heap.extractMin().intValue());
        assertEquals(0, heap.size());
    }
}
