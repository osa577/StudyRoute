package com.studyroute.backend.features.debtdetector.model;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecoveryModelTest {

    private static final Instant NOW =
            Instant.parse("2026-12-01T06:00:00Z");

    private RecoveryItem item(
            int key,
            int minutes,
            RecoveryItemStatus status,
            Instant completedAt) {

        return new RecoveryItem(
                0L, 1L, 1L, 1L,
                "Complete Java",
                "Complete foundational learning",
                "Incomplete foundation",
                key,
                minutes,
                status,
                completedAt,
                NOW,
                NOW
        );
    }

    @Test
    void shouldCreateDraftPlan() {

        var plan = new RecoveryPlan(
                0L, 1L, "Recovery Plan",
                RecoveryPlanStatus.DRAFT,
                NOW, NOW);

        assertEquals(
                RecoveryPlanStatus.DRAFT,
                plan.planStatus());
    }

    @Test
    void shouldRejectBlankPlanTitle() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new RecoveryPlan(
                        0L, 1L, " ",
                        RecoveryPlanStatus.DRAFT,
                        NOW, NOW));
    }

    @Test
    void shouldRejectInvalidPriorityKey() {

        assertThrows(
                IllegalArgumentException.class,
                () -> item(
                        1001, 60,
                        RecoveryItemStatus.PENDING,
                        null));
    }

    @Test
    void shouldRejectInvalidDuration() {

        assertThrows(
                IllegalArgumentException.class,
                () -> item(
                        100, 0,
                        RecoveryItemStatus.PENDING,
                        null));
    }

    @Test
    void shouldRequireCompletionTimestamp() {

        assertThrows(
                IllegalArgumentException.class,
                () -> item(
                        100, 60,
                        RecoveryItemStatus.COMPLETED,
                        null));
    }

    @Test
    void shouldRecognizeActiveRecoveryItem() {

        assertTrue(item(
                100, 60,
                RecoveryItemStatus.PENDING,
                null).isActive());
    }

    @Test
    void shouldRecognizeCompletedRecoveryItem() {

        assertFalse(item(
                100, 60,
                RecoveryItemStatus.COMPLETED,
                NOW).isActive());
    }

    @Test
    void shouldDeterminePriorityCategory() {

        assertEquals(
                PriorityCategory.CRITICAL,
                item(
                        100, 60,
                        RecoveryItemStatus.PENDING,
                        null).priorityCategory());
    }
}