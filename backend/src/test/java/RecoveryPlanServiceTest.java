package com.studyroute.backend.features.debtdetector.service;

import com.studyroute.backend.common.contract.TopicReader;
import com.studyroute.backend.common.contract.PrerequisiteReader;
import com.studyroute.backend.common.contract.ProgressReader;

import com.studyroute.backend.common.model.Topic;
import com.studyroute.backend.common.model.TopicPrerequisite;

import com.studyroute.backend.features.debtdetector.algorithm.DependencyImpactAnalyzer;
import com.studyroute.backend.features.debtdetector.algorithm.LearningDebtDetector;
import com.studyroute.backend.features.debtdetector.algorithm.PrerequisiteEligibilityAnalyzer;
import com.studyroute.backend.features.debtdetector.algorithm.RecoveryPlanGenerator;
import com.studyroute.backend.features.debtdetector.algorithm.RecoveryPriorityCalculator;
import com.studyroute.backend.features.debtdetector.repository.AcademicTaskRepository;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RecoveryPlanServiceTest {

    private static final Instant NOW =
            Instant.parse("2026-12-01T06:00:00Z");

    private TopicReader topicReader;
    private PrerequisiteReader prerequisiteReader;
    private ProgressReader progressReader;
    private AcademicTaskRepository taskRepository;

    private RecoveryPlanService service;

    @BeforeEach
    void setUp() {

        topicReader = mock(TopicReader.class);

        prerequisiteReader =
                mock(PrerequisiteReader.class);

        progressReader =
                mock(ProgressReader.class);

        taskRepository =
                mock(AcademicTaskRepository.class);

        RecoveryPlanGenerator generator =
                new RecoveryPlanGenerator(
                        new LearningDebtDetector(
                                new DependencyImpactAnalyzer()),
                        new RecoveryPriorityCalculator(),
                        new PrerequisiteEligibilityAnalyzer()
                );

        service = new RecoveryPlanService(
                topicReader,
                prerequisiteReader,
                progressReader,
                taskRepository,
                generator
        );
    }

    private Topic topic(long id) {

        return new Topic(
                id,
                1L,
                1L,
                "Topic " + id,
                "Test",
                60,
                NOW,
                NOW
        );
    }

    @Test
    void shouldReadAllRequiredAcademicData() {

        when(topicReader.findByStudentId(1L))
                .thenReturn(List.of());

        when(prerequisiteReader.findByStudentId(1L))
                .thenReturn(List.of());

        when(progressReader.findStoredByStudentId(1L))
                .thenReturn(List.of());

        when(taskRepository.findAllByStudent(1L))
                .thenReturn(List.of());

        service.generateRecoveryPlan(1L);

        verify(topicReader).findByStudentId(1L);
        verify(prerequisiteReader).findByStudentId(1L);
        verify(progressReader).findStoredByStudentId(1L);
        verify(taskRepository).findAllByStudent(1L);
    }

    @Test
    void shouldGenerateRecoveryPlanUsingSharedData() {

        when(topicReader.findByStudentId(1L))
                .thenReturn(List.of(topic(1), topic(2)));

        when(prerequisiteReader.findByStudentId(1L))
                .thenReturn(List.of(
                        new TopicPrerequisite(
                                1L, 1L, 2L, NOW)));

        when(progressReader.findStoredByStudentId(1L))
                .thenReturn(List.of());

        when(taskRepository.findAllByStudent(1L))
                .thenReturn(List.of());

        var result = service.generateRecoveryPlan(1L);

        assertEquals(1, result.totalActivities());
        assertEquals(60, result.totalEstimatedMinutes());
        assertEquals(1, result.eligibleCount());
    }

    @Test
    void shouldReturnEmptyPlanWithoutAcademicData() {

        when(topicReader.findByStudentId(1L))
                .thenReturn(List.of());

        when(prerequisiteReader.findByStudentId(1L))
                .thenReturn(List.of());

        when(progressReader.findStoredByStudentId(1L))
                .thenReturn(List.of());

        when(taskRepository.findAllByStudent(1L))
                .thenReturn(List.of());

        assertTrue(
                service.generateRecoveryPlan(1L)
                        .activities().isEmpty());
    }

    @Test
    void shouldRejectInvalidStudentBeforeReadingData() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.generateRecoveryPlan(0L)
        );

        verifyNoInteractions(
                topicReader,
                prerequisiteReader,
                progressReader,
                taskRepository
        );
    }
}