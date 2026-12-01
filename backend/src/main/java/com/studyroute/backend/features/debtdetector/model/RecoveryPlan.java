package com.studyroute.backend.features.debtdetector.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Represents a recovery plan stored in MariaDB.
 */
public record RecoveryPlan(

        long recoveryPlanId,
        long studentId,
        String planTitle,
        RecoveryPlanStatus planStatus,
        Instant generatedAt,
        Instant updatedAt

) {

    public RecoveryPlan {

        if (recoveryPlanId < 0) {
            throw new IllegalArgumentException(
                    "Recovery plan ID cannot be negative");
        }

        if (studentId <= 0) {
            throw new IllegalArgumentException(
                    "Student ID must be positive");
        }

        Objects.requireNonNull(
                planTitle, "planTitle");

        planTitle = planTitle.strip();

        if (planTitle.isEmpty()
                || planTitle.codePointCount(
                        0, planTitle.length()) > 200) {

            throw new IllegalArgumentException(
                    "Plan title must contain 1 to 200 characters");
        }

        Objects.requireNonNull(
                planStatus, "planStatus");

        Objects.requireNonNull(
                generatedAt, "generatedAt");

        Objects.requireNonNull(
                updatedAt, "updatedAt");
    }
}