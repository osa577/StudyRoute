package com.studyroute.backend.features.debtdetector.model;

import java.util.List;
import java.util.Objects;

/**
 * Represents a recommended learning debt
 * recovery activity.
 */
public record RecoveryActivity(

        PrioritizedDebt prioritizedDebt,
        RecoveryActivityType activityType,
        int estimatedMinutes,
        List<Long> missingPrerequisiteIds

) {

    public RecoveryActivity {

        Objects.requireNonNull(
                prioritizedDebt, "prioritizedDebt");

        Objects.requireNonNull(
                activityType, "activityType");

        if (estimatedMinutes <= 0) {
            throw new IllegalArgumentException(
                    "Estimated minutes must be positive");
        }

        missingPrerequisiteIds =
                List.copyOf(missingPrerequisiteIds);
    }

    public long topicId() {

        return prioritizedDebt.debt().topicId();
    }

    public String topicName() {

        return prioritizedDebt.debt().topicName();
    }

    public int priorityKey() {

        return prioritizedDebt.priority().priorityKey();
    }

    public PriorityCategory priorityCategory() {

        return prioritizedDebt.priority().category();
    }

    public boolean eligible() {

        return missingPrerequisiteIds.isEmpty();
    }

    public String explanation() {

        if (activityType
                == RecoveryActivityType.COMPLETE_TOPIC) {

            return "Complete foundational topic: "
                    + topicName();
        }

        return "Revise low-confidence topic: "
                + topicName();
    }
}