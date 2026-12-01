package com.studyroute.backend.features.debtdetector.model;

import java.util.List;
import java.util.Objects;

public record RecoveryPlanDetails(
        RecoveryPlan plan,
        List<RecoveryItem> items
) {

    public RecoveryPlanDetails {
        Objects.requireNonNull(plan, "plan");
        items = List.copyOf(items);
    }

    public long totalEstimatedMinutes() {

        return items.stream()
                .mapToLong(RecoveryItem::estimatedMinutes)
                .sum();
    }

    public long completedCount() {

        return items.stream()
                .filter(item ->
                        item.recoveryStatus()
                        == RecoveryItemStatus.COMPLETED)
                .count();
    }
}