package com.studyroute.backend.features.debtdetector.controller;

import com.studyroute.backend.common.contract.TopicReader;
import com.studyroute.backend.common.contract.PrerequisiteReader;
import com.studyroute.backend.features.debtdetector.algorithm.DependencyImpactAnalyzer;
import com.studyroute.backend.features.debtdetector.dto.RecoveryApiDtos.*;
import com.studyroute.backend.features.debtdetector.model.RecoveryResult;
import com.studyroute.backend.features.debtdetector.service.RecoveryPlanManagementService;
import com.studyroute.backend.features.debtdetector.service.DebtServiceException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LearningDebtControllerTest {

    private RecoveryPlanManagementService service;
    private TopicReader topics;
    private PrerequisiteReader prerequisites;
    private LearningDebtController controller;

    @BeforeEach
    void setUp() {

        service = mock(
                RecoveryPlanManagementService.class);

        topics = mock(TopicReader.class);
        prerequisites = mock(PrerequisiteReader.class);

        controller = new LearningDebtController(
                service,
                topics,
                prerequisites,
                new DependencyImpactAnalyzer()
        );
    }

    @Test
    void shouldRetrieveLearningDebt() {

        when(service.preview(1L, List.of()))
                .thenReturn(new RecoveryResult(
                        Instant.now(), List.of()));

        var response = controller.getDebt(1L);

        assertEquals(true, response.get("success"));

        var data = (AnalysisResponse)
                response.get("data");

        assertEquals(0, data.totalDebtTopics());
    }

    @Test
    void shouldPassSelectedSubjectsToService() {

        when(service.preview(1L, List.of(5L)))
                .thenReturn(new RecoveryResult(
                        Instant.now(), List.of()));

        controller.analyze(
                1L, new AnalyzeRequest(List.of(5L)));

        verify(service).preview(1L, List.of(5L));
    }

    @Test
    void shouldRejectUnauthenticatedStudent() {

        assertThrows(
                DebtServiceException.class,
                () -> controller.getDebt(null));

        verifyNoInteractions(service);
    }

    @Test
    void shouldRejectUnknownTopic() {

        when(topics.findById(1L, 99L))
                .thenReturn(Optional.empty());

        assertThrows(
                DebtServiceException.class,
                () -> controller.impact(1L, 99L));

        verifyNoInteractions(prerequisites);
    }
}