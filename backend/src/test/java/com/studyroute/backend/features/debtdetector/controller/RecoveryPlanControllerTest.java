package com.studyroute.backend.features.debtdetector.controller;

import com.studyroute.backend.features.debtdetector.dto.RecoveryApiDtos.*;
import com.studyroute.backend.features.debtdetector.model.*;
import com.studyroute.backend.features.debtdetector.service.RecoveryPlanManagementService;
import com.studyroute.backend.features.debtdetector.service.DebtServiceException;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RecoveryPlanControllerTest {

    private RecoveryPlanManagementService service;
    private RecoveryPlanController controller;

    @BeforeEach
    void setUp() {

        service = mock(
                RecoveryPlanManagementService.class);

        controller = new RecoveryPlanController(service);
    }

    private RecoveryPlanDetails details(long id) {

        Instant now = Instant.now();

        return new RecoveryPlanDetails(
                new RecoveryPlan(
                        id,
                        1L,
                        "Test Recovery Plan",
                        RecoveryPlanStatus.DRAFT,
                        now,
                        now),
                List.of()
        );
    }

    @Test
    void shouldReturnCreatedPlan() {

        when(service.generateAndSave(
                1L, "Test Recovery Plan", List.of()))
                .thenReturn(details(1L));

        var response = controller.generate(
                1L,
                new GenerateRequest(
                        "Test Recovery Plan",
                        List.of()));

        assertEquals(
                201, response.getStatusCode().value());

        assertEquals(
                "/api/v1/recovery-plans/1",
                response.getHeaders()
                        .getLocation().toString());
    }

    @Test
    void shouldRetrievePlanDetails() {

        when(service.getPlan(1L, 1L))
                .thenReturn(details(1L));

        var response = controller.getPlan(1L, 1L);

        assertEquals(true, response.get("success"));

        var data = (PlanResponse) response.get("data");

        assertEquals(1L, data.recoveryPlanId());
    }

    @Test
    void shouldRetrieveEmptyPlanCollection() {

        when(service.getPlans(1L))
                .thenReturn(List.of());

        var response = controller.list(1L);

        assertEquals(List.of(), response.get("data"));
    }

    @Test
    void shouldReturnNewDraftAfterRecalculation() {

        when(service.recalculate(
                1L, 1L, null, List.of()))
                .thenReturn(details(2L));

        var response = controller.recalculate(
                1L, 1L, null);

        assertEquals(
                201, response.getStatusCode().value());

        assertEquals(
                "/api/v1/recovery-plans/2",
                response.getHeaders()
                        .getLocation().toString());
    }

    @Test
    void shouldRejectUnauthenticatedRequest() {

        assertThrows(
                DebtServiceException.class,
                () -> controller.list(null));

        verifyNoInteractions(service);
    }
}