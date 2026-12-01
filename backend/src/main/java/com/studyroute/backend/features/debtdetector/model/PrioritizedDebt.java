package com.studyroute.backend.features.debtdetector.model;

import java.util.Comparator;
import java.util.Objects;

/**
 * Combines detected learning debt with its calculated
 * recovery priority.
 */
public record PrioritizedDebt(
        DebtAssessment debt,
        RecoveryPriority priority
) {

    public PrioritizedDebt {
        Objects.requireNonNull(debt, "debt");
        Objects.requireNonNull(priority, "priority");
    }

    public static final Comparator<PrioritizedDebt> COMPARATOR =
            Comparator.comparingInt(
                    (PrioritizedDebt item) ->
                            item.priority().priorityKey())
                    .thenComparing(
                            item -> item.priority().earliestDeadline(),
                            Comparator.nullsLast(
                                    Comparator.naturalOrder()))
                    .thenComparingLong(
                            item -> item.debt().topicId());
}