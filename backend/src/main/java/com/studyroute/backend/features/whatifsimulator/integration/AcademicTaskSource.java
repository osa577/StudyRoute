package com.studyroute.backend.features.whatifsimulator.integration;

// INTEGRATION-TODO(Appu tasks): implement with a @Component adapter over the Debt Detector task service.
import java.time.Instant;
import java.util.List;

/**
 * Integration port for the Debt Detector's academic tasks (owned by Appu). No implementation exists on this
 * branch. When the Debt Detector merges, add a small @Component adapter that implements this interface by
 * delegating to the agreed AcademicTaskReader/task service. Until then the simulator reports an
 * INTEGRATION_PENDING warning instead of pretending there are no tasks.
 */
public interface AcademicTaskSource {

    /** Pending or in-progress tasks of the student. Completed and cancelled tasks are excluded. */
    List<TaskActivity> findSchedulableTasks(long studentId);

    /**
     * Applies an accepted hypothetical deadline through the task owner's validation rules.
     * Must participate in the caller's transaction. Returns false if the task is missing or not owned.
     */
    boolean updateDeadline(long studentId, long taskId, Instant newDeadline);

    record TaskActivity(long taskId, Long topicId, String title, Instant deadline, int priorityLevel,
                        int estimatedMinutes) {}
}
