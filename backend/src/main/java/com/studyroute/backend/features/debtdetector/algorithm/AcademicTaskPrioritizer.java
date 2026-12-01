package com.studyroute.backend.features.debtdetector.algorithm;

import com.studyroute.backend.features.debtdetector.model.AcademicTask;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Component;

@Component
public class AcademicTaskPrioritizer {

    public Comparator<AcademicTask> comparator(Instant now) {

        Objects.requireNonNull(now, "Current time is required");

        return Comparator
                .comparingInt(
                        (AcademicTask task) -> urgencyGroup(task, now))
                .thenComparing(
                        AcademicTask::deadline,
                        Comparator.nullsLast(
                                Comparator.naturalOrder()))
                .thenComparingInt(
                        AcademicTask::priorityLevel)
                .thenComparingLong(
                        AcademicTask::taskId);
    }

    private int urgencyGroup(
            AcademicTask task,
            Instant now) {

        if (task.deadline() == null) {
            return 2;
        }

        if (task.isOverdue(now)) {
            return 0;
        }

        return 1;
    }

    public List<AcademicTask> prioritize(
            Collection<AcademicTask> tasks,
            Instant now) {

        Objects.requireNonNull(tasks, "Tasks are required");
        Objects.requireNonNull(now, "Current time is required");

        List<AcademicTask> activeTasks = tasks.stream()
                .filter(AcademicTask::isActive)
                .toList();

        BinaryMinHeap<AcademicTask> heap =
                new BinaryMinHeap<>(comparator(now));

        heap.heapify(activeTasks);

        List<AcademicTask> prioritizedTasks =
                new ArrayList<>(activeTasks.size());

        while (!heap.isEmpty()) {
            prioritizedTasks.add(heap.extractMin());
        }

        return List.copyOf(prioritizedTasks);
    }
}