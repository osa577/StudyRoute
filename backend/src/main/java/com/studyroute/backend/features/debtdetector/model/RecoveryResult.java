package com.studyroute.backend.features.debtdetector.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Contains the generated recovery plan
 * and its calculated summary information.
 */
public record RecoveryResult(

        Instant generatedAt,
        List<RecoveryActivity> activities

) {

    public RecoveryResult {

        Objects.requireNonNull(
                generatedAt, "generatedAt");

        activities = List.copyOf(activities);
    }

    public int totalActivities() {

        return activities.size();
    }

    public long totalEstimatedMinutes() {

        return activities.stream()
                .mapToLong(
                        RecoveryActivity::estimatedMinutes)
                .sum();
    }

    public List<RecoveryActivity> eligibleActivities() {

        return activities.stream()
                .filter(RecoveryActivity::eligible)
                .toList();
    }

    public List<RecoveryActivity> blockedActivities() {

        return activities.stream()
                .filter(activity -> !activity.eligible())
                .toList();
    }

    public int eligibleCount() {

        return eligibleActivities().size();
    }

    public int blockedCount() {

        return blockedActivities().size();
    }
}