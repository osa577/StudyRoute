package com.studyroute.backend.features.debtdetector.service;

import com.studyroute.backend.common.contract.TopicReader;
import com.studyroute.backend.common.contract.PrerequisiteReader;
import com.studyroute.backend.common.contract.ProgressReader;

import com.studyroute.backend.common.model.Topic;
import com.studyroute.backend.common.model.TopicPrerequisite;
import com.studyroute.backend.common.model.TopicProgress;
import com.studyroute.backend.common.model.enums.CompletionStatus;

import com.studyroute.backend.features.debtdetector.algorithm.DependencyImpactAnalyzer;
import com.studyroute.backend.features.debtdetector.algorithm.LearningDebtDetector;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LearningDebtServiceTest {

    private static final Instant NOW =
            Instant.parse("2026-11-30T10:00:00Z");

    private TopicReader topicReader;
    private PrerequisiteReader prerequisiteReader;
    private ProgressReader progressReader;

    private LearningDebtService service;

    @BeforeEach
    void setUp() {

        topicReader = mock(TopicReader.class);

        prerequisiteReader =
                mock(PrerequisiteReader.class);

        progressReader = mock(ProgressReader.class);

        LearningDebtDetector detector =
                new LearningDebtDetector(
                        new DependencyImpactAnalyzer());

        service = new LearningDebtService(
                topicReader,
                prerequisiteReader,
                progressReader,
                detector
        );
    }

    private Topic topic(long id) {

        return new Topic(
                id,
                1L,
                1L,
                "Topic " + id,
                "Test topic",
                60,
                NOW,
                NOW
        );
    }

    @Test
    void shouldRetrieveDataFromSharedReaders() {

        when(topicReader.findByStudentId(1L))
                .thenReturn(List.of());

        when(prerequisiteReader.findByStudentId(1L))
                .thenReturn(List.of());

        when(progressReader.findStoredByStudentId(1L))
                .thenReturn(List.of());

        service.detectLearningDebt(1L);

        verify(topicReader).findByStudentId(1L);

        verify(prerequisiteReader)
                .findByStudentId(1L);

        verify(progressReader)
                .findStoredByStudentId(1L);
    }

    @Test
    void shouldDetectDebtUsingSharedData() {

        when(topicReader.findByStudentId(1L))
                .thenReturn(List.of(
                        topic(1),
                        topic(2)));

        when(prerequisiteReader.findByStudentId(1L))
                .thenReturn(List.of(
                        new TopicPrerequisite(
                                1L, 1L, 2L, NOW)));

        when(progressReader.findStoredByStudentId(1L))
                .thenReturn(List.of());

        var result = service.detectLearningDebt(1L);

        assertEquals(1, result.size());

        assertEquals(1L, result.get(0).topicId());

        assertEquals(1, result.get(0).impactCount());

        assertTrue(result.get(0).requiresCompletion());
    }

    @Test
    void shouldReturnNoDebtForCompletedFoundation() {

        when(topicReader.findByStudentId(1L))
                .thenReturn(List.of(
                        topic(1),
                        topic(2)));

        when(prerequisiteReader.findByStudentId(1L))
                .thenReturn(List.of(
                        new TopicPrerequisite(
                                1L, 1L, 2L, NOW)));

        when(progressReader.findStoredByStudentId(1L))
                .thenReturn(List.of(
                        new TopicProgress(
                                1L,
                                1L,
                                CompletionStatus.COMPLETED,
                                90,
                                NOW,
                                NOW)));

        assertTrue(
                service.detectLearningDebt(1L).isEmpty());
    }

    @Test
    void shouldReturnEmptyResultForNoTopics() {

        when(topicReader.findByStudentId(1L))
                .thenReturn(List.of());

        when(prerequisiteReader.findByStudentId(1L))
                .thenReturn(List.of());

        when(progressReader.findStoredByStudentId(1L))
                .thenReturn(List.of());

        assertTrue(
                service.detectLearningDebt(1L).isEmpty());
    }

    @Test
    void shouldRejectInvalidStudentId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.detectLearningDebt(0L)
        );

        verifyNoInteractions(
                topicReader,
                prerequisiteReader,
                progressReader
        );
    }
}