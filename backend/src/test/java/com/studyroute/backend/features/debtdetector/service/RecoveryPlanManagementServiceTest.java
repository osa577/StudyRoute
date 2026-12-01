package com.studyroute.backend.features.debtdetector.service;

import com.studyroute.backend.common.contract.*;
import com.studyroute.backend.features.debtdetector.algorithm.PrerequisiteEligibilityAnalyzer;
import com.studyroute.backend.features.debtdetector.model.*;
import com.studyroute.backend.features.debtdetector.repository.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RecoveryPlanManagementServiceTest {

    private static final Instant NOW =
            Instant.parse("2026-12-01T06:00:00Z");

    private RecoveryPlanRepository plans;
    private RecoveryItemRepository items;
    private RecoveryPlanService generator;

    private SubjectReader subjects;
    private TopicReader topics;
    private PrerequisiteReader prerequisites;
    private ProgressReader progress;

    private RecoveryPlanManagementService service;

    @BeforeEach
    void setUp() {

        plans = mock(RecoveryPlanRepository.class);
        items = mock(RecoveryItemRepository.class);
        generator = mock(RecoveryPlanService.class);

        subjects = mock(SubjectReader.class);
        topics = mock(TopicReader.class);
        prerequisites = mock(PrerequisiteReader.class);
        progress = mock(ProgressReader.class);

        service = new RecoveryPlanManagementService(
                plans,
                items,
                generator,
                subjects,
                topics,
                prerequisites,
                progress,
                new PrerequisiteEligibilityAnalyzer()
        );
    }

    private RecoveryPlan plan(RecoveryPlanStatus status) {

        return new RecoveryPlan(
                1L, 1L,
                "Test Recovery Plan",
                status,
                NOW, NOW);
    }

    private RecoveryItem pendingItem() {

        return new RecoveryItem(
                1L, 1L, 1L, 1L,
                "Complete Java",
                "Complete foundational topic",
                "INCOMPLETE_FOUNDATION",
                200,
                60,
                RecoveryItemStatus.PENDING,
                null, NOW, NOW);
    }

    @Test
    void shouldRetrieveStudentPlans() {

        when(plans.findAllByStudent(1L))
                .thenReturn(List.of(
                        plan(RecoveryPlanStatus.DRAFT)));

        assertEquals(1, service.getPlans(1L).size());

        verify(plans).findAllByStudent(1L);
    }

    @Test
    void shouldRejectUnknownPlan() {

        when(plans.findById(1L, 99L))
                .thenReturn(Optional.empty());

        assertThrows(
                DebtServiceException.class,
                () -> service.getPlan(1L, 99L));

        verifyNoInteractions(items);
    }

    @Test
    void shouldRejectBlankTitle() {

        assertThrows(
                DebtServiceException.class,
                () -> service.generateAndSave(
                        1L, " ", List.of()));

        verifyNoInteractions(plans, items, generator);
    }

    @Test
    void shouldSaveEmptyDraftPlan() {

        when(topics.findByStudentId(1L))
                .thenReturn(List.of());

        when(prerequisites.findByStudentId(1L))
                .thenReturn(List.of());

        when(generator.generateRecoveryPlan(1L))
                .thenReturn(new RecoveryResult(
                        NOW, List.of()));

        when(plans.insert(any(RecoveryPlan.class)))
                .thenReturn(1L);

        when(plans.findById(1L, 1L))
                .thenReturn(Optional.of(
                        plan(RecoveryPlanStatus.DRAFT)));

        when(items.findByPlanId(1L, 1L))
                .thenReturn(List.of());

        var result = service.generateAndSave(
                1L, "Test Recovery Plan", List.of());

        assertEquals(
                RecoveryPlanStatus.DRAFT,
                result.plan().planStatus());

        assertTrue(result.items().isEmpty());

        verify(plans).insert(any(RecoveryPlan.class));
        verify(items, never()).insert(any());
    }

    @Test
    void shouldRejectInvalidPlanTransition() {

        when(plans.lockById(1L, 1L))
                .thenReturn(Optional.of(
                        plan(RecoveryPlanStatus.DRAFT)));

        assertThrows(
                DebtServiceException.class,
                () -> service.updatePlanStatus(
                        1L, 1L,
                        RecoveryPlanStatus.COMPLETED));
    }

    @Test
    void shouldRejectCompletingUnfinishedPlan() {

        when(plans.lockById(1L, 1L))
                .thenReturn(Optional.of(
                        plan(RecoveryPlanStatus.ACTIVE)));

        when(items.findByPlanId(1L, 1L))
                .thenReturn(List.of(pendingItem()));

        assertThrows(
                DebtServiceException.class,
                () -> service.updatePlanStatus(
                        1L, 1L,
                        RecoveryPlanStatus.COMPLETED));
    }

    @Test
    void shouldRejectUnknownRecoveryItem() {

        when(items.findById(1L, 99L))
                .thenReturn(Optional.empty());

        assertThrows(
                DebtServiceException.class,
                () -> service.updateItemStatus(
                        1L, 99L,
                        RecoveryItemStatus.COMPLETED));
    }

    @Test
    void shouldRejectProgressOnDraftPlan() {

        when(items.findById(1L, 1L))
                .thenReturn(Optional.of(pendingItem()));

        when(plans.lockById(1L, 1L))
                .thenReturn(Optional.of(
                        plan(RecoveryPlanStatus.DRAFT)));

        assertThrows(
                DebtServiceException.class,
                () -> service.updateItemStatus(
                        1L, 1L,
                        RecoveryItemStatus.IN_PROGRESS));
    }
}