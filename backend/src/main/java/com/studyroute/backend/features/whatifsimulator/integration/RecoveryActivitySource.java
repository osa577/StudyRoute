package com.studyroute.backend.features.whatifsimulator.integration;

// INTEGRATION-TODO(Appu recovery): implement with a @Component adapter over the recovery plan service.
import java.util.List;

/**
 * Integration port for the Debt Detector's prioritized recovery items (owned by Appu). No implementation on
 * this branch; see {@link AcademicTaskSource} for the integration plan.
 */
public interface RecoveryActivitySource {

    /** Pending or in-progress recovery items of the student's active recovery plan(s). */
    List<RecoveryActivity> findSchedulableItems(long studentId);

    record RecoveryActivity(long recoveryItemId, long topicId, String title, int priorityKey, int estimatedMinutes) {}
}
