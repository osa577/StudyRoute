package com.studyroute.backend.features.debtdetector.algorithm;

import com.studyroute.backend.common.model.TopicPrerequisite;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DependencyImpactAnalyzerTest {

    private final DependencyImpactAnalyzer analyzer =
            new DependencyImpactAnalyzer();

    private TopicPrerequisite edge(long from, long to) {
        return new TopicPrerequisite(
                1L, from, to, Instant.now());
    }

    @Test
    void shouldFindDirectDependentTopics() {

        var edges = List.of(
                edge(1, 2),
                edge(1, 3)
        );

        assertEquals(
                List.of(2L, 3L),
                analyzer.findAffectedTopics(1, 1, edges)
        );
    }

    @Test
    void shouldFindIndirectDependentTopics() {

        var edges = List.of(
                edge(1, 2),
                edge(2, 3),
                edge(3, 4)
        );

        assertEquals(
                List.of(2L, 3L, 4L),
                analyzer.findAffectedTopics(1, 1, edges)
        );
    }

    @Test
    void shouldNotCountSameTopicTwice() {

        var edges = List.of(
                edge(1, 2),
                edge(1, 3),
                edge(2, 4),
                edge(3, 4)
        );

        assertEquals(
                3,
                analyzer.calculateImpact(1, 1, edges)
        );
    }

    @Test
    void shouldHandleCircularDependencies() {

        var edges = List.of(
                edge(1, 2),
                edge(2, 3),
                edge(3, 1)
        );

        assertEquals(
                List.of(2L, 3L),
                analyzer.findAffectedTopics(1, 1, edges)
        );
    }

    @Test
    void shouldIgnoreDisconnectedTopics() {

        var edges = List.of(
                edge(1, 2),
                edge(3, 4)
        );

        assertEquals(
                List.of(2L),
                analyzer.findAffectedTopics(1, 1, edges)
        );
    }

    @Test
    void shouldReturnZeroWhenNoDependenciesExist() {

        assertEquals(
                0,
                analyzer.calculateImpact(1, 1, List.of())
        );
    }

    @Test
    void shouldIgnoreOtherStudentsDependencies() {

        var edges = List.of(
                edge(1, 2),
                new TopicPrerequisite(
                        2L, 2L, 3L, Instant.now())
        );

        assertEquals(
                List.of(2L),
                analyzer.findAffectedTopics(1, 1, edges)
        );
    }

    @Test
    void shouldIgnoreDuplicateEdges() {

        var edges = List.of(
                edge(1, 2),
                edge(1, 2)
        );

        assertEquals(
                1,
                analyzer.calculateImpact(1, 1, edges)
        );
    }

    @Test
    void shouldRejectInvalidTopicId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> analyzer.calculateImpact(
                        1, 0, List.of())
        );
    }

    @Test
    void shouldRejectInvalidStudentId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> analyzer.calculateImpact(
                        0, 1, List.of())
        );
    }
}