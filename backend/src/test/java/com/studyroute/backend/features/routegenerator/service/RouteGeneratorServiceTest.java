package com.studyroute.backend.features.routegenerator.service;

import com.studyroute.backend.features.routegenerator.repository.TopicPrerequisiteRepository;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;

/** Local MariaDB only. No outer test transaction: service transactions run normally. */
@SpringBootTest
class RouteGeneratorServiceTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired SubjectService subjects;
    @Autowired TopicService topics;
    @Autowired TopicPrerequisiteService prerequisites;
    @Autowired LearningRouteService routes;
    @Autowired TopicPrerequisiteRepository edges;

    private final String fixture = "route-service-" + UUID.randomUUID();
    private boolean verifiedDatabase;
    private long owner;
    private long other;
    private long subject;

    @BeforeEach
    void setup() {
        assertEquals("studyroute", jdbc.queryForObject("SELECT DATABASE()", String.class),
                "Run only against the local StudyRoute development database");
        verifiedDatabase = true;
        owner = createStudent(fixture + "-owner@example.invalid");
        other = createStudent(fixture + "-other@example.invalid");
        subject = subjects.create(owner, "Programming", null).subjectId();
    }

    private long createStudent(String email) {
        LocalDateTime utc = LocalDateTime.now(ZoneOffset.UTC);
        jdbc.update("INSERT INTO students (full_name, email, password_hash, timezone, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?)",
                "Route Service Test", email, "!TEST_ACCOUNT_NO_LOGIN!", "Asia/Colombo", utc, utc);
        return jdbc.queryForObject("SELECT student_id FROM students WHERE email = ?", Long.class, email);
    }

    @AfterEach
    void cleanup() {
        if (!verifiedDatabase) return;
        // Only delete the unique test accounts and their academic records.
        // If execution is forcibly interrupted, these fictional records may remain.
        for (String email : List.of(fixture + "-owner@example.invalid", fixture + "-other@example.invalid")) {
            for (long id : jdbc.queryForList("SELECT student_id FROM students WHERE email = ?", Long.class, email)) {
                jdbc.update("DELETE FROM topic_prerequisites WHERE student_id = ?", id);
                jdbc.update("DELETE FROM topic_progress WHERE student_id = ?", id);
                jdbc.update("DELETE FROM topics WHERE student_id = ?", id);
                jdbc.update("DELETE FROM subjects WHERE student_id = ?", id);
                jdbc.update("DELETE FROM students WHERE student_id = ? AND email = ?", id, email);
            }
        }
    }

    private long topic(String name) {
        return topics.create(owner, subject, name, null, 60).topicId();
    }

    private void completed(long topicId, boolean done) {
        LocalDateTime utc = LocalDateTime.now(ZoneOffset.UTC);
        jdbc.update("INSERT INTO topic_progress (student_id, topic_id, completion_status, completed_at, updated_at) VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE completion_status = VALUES(completion_status), completed_at = VALUES(completed_at), updated_at = VALUES(updated_at)",
                owner, topicId, done ? "COMPLETED" : "NOT_STARTED", done ? utc : null, utc);
    }

    private void error(String code, org.junit.jupiter.api.function.Executable operation) {
        assertEquals(code, assertThrows(RouteServiceException.class, operation).getCode());
    }

    private List<Long> order(LearningRouteService.RouteResult result) {
        return result.recommendedOrder().stream().map(LearningRouteService.RouteItem::topicId).toList();
    }

    @Test
    void subjectAndTopicManagement() {
        assertEquals("Java", subjects.update(owner, subject, "Java", "Updated").subjectName());
        long a = topic("Arrays");
        assertEquals(90, topics.update(owner, a, "Advanced Arrays", null, 90).estimatedMinutes());
        assertEquals(1, topics.findBySubject(owner, subject).size());
        error("RESOURCE_IN_USE", () -> subjects.delete(owner, subject));
        topics.delete(owner, a);
        error("RESOURCE_NOT_FOUND", () -> topics.findById(owner, a));
        subjects.delete(owner, subject);
        assertTrue(subjects.findAll(owner).isEmpty());
    }

    @Test
    void rejectsInvalidAndDuplicateInputs() {
        error("VALIDATION_ERROR", () -> subjects.create(owner, "  ", null));
        error("DUPLICATE_RESOURCE", () -> subjects.create(owner, "Programming", null));
        error("VALIDATION_ERROR", () -> topics.create(owner, subject, "Invalid", null, 0));
        long a = topic("Fundamentals");
        long b = topic("Loops");
        error("DUPLICATE_RESOURCE", () -> topic("Fundamentals"));
        error("VALIDATION_ERROR", () -> prerequisites.create(owner, a, a));
        prerequisites.create(owner, a, b);
        error("DUPLICATE_RESOURCE", () -> prerequisites.create(owner, a, b));
        assertEquals(1, prerequisites.findAll(owner).size());
    }

    @Test
    void preventsCrossStudentAccess() {
        long a = topic("Arrays");
        long otherSubject = subjects.create(other, "Other", null).subjectId();
        long b = topics.create(other, otherSubject, "Private topic", null, 30).topicId();
        error("RESOURCE_NOT_FOUND", () -> subjects.findById(other, subject));
        error("RESOURCE_NOT_FOUND", () -> topics.update(other, a, "Unauthorized", null, 10));
        error("RESOURCE_NOT_FOUND", () -> prerequisites.create(owner, a, b));
        error("RESOURCE_NOT_FOUND", () -> routes.generate(owner, Set.of(otherSubject), false));
        assertEquals(List.of(a), order(routes.generate(owner, Set.of(), false)));
        assertEquals(List.of(b), order(routes.generate(other, Set.of(), false)));
    }

    @Test
    void rejectsCycleWithoutPersistingInvalidEdge() {
        long a = topic("Fundamentals");
        long b = topic("Loops");
        long c = topic("Arrays");
        prerequisites.create(owner, a, b);
        prerequisites.create(owner, b, c);
        var ex = assertThrows(RouteServiceException.class, () -> prerequisites.create(owner, c, a));
        assertEquals("CIRCULAR_DEPENDENCY", ex.getCode());
        assertEquals(List.of(c, a, b, c), ex.getCycleTopicIds());
        assertFalse(edges.exists(owner, c, a));
        assertEquals(2, edges.findAllByStudentId(owner).size());
        assertTrue(routes.validate(owner).valid());
        assertEquals(List.of(a, b, c), order(routes.generate(owner, Set.of(), false)));
    }

    @Test
    void generatesCrossSubjectRouteAndGraph() {
        long a = topic("Fundamentals");
        long b = topic("Loops");
        long advanced = subjects.create(owner, "Algorithms", null).subjectId();
        long c = topics.create(owner, advanced, "Graphs", null, 90).topicId();
        prerequisites.create(owner, a, b);
        prerequisites.create(owner, b, c);
        var route = routes.generate(owner, Set.of(advanced), false);
        assertEquals(List.of(a, b, c), order(route));
        assertEquals(3, route.totalTopics());
        assertEquals(List.of(a), route.eligibleTopics());
        assertEquals(3, routes.graph(owner).nodes().size());
        assertEquals(2, routes.graph(owner).edges().size());
    }

    @Test
    void recalculatesRouteAfterProgressChanges() {
        long a = topic("Fundamentals");
        long b = topic("Loops");
        long c = topic("Arrays");
        prerequisites.create(owner, a, c);
        prerequisites.create(owner, b, c);
        completed(a, true);
        var route = routes.generate(owner, Set.of(), false);
        assertEquals(1, route.completedTopics());
        assertEquals(List.of(b, c), order(route));
        assertEquals(List.of(b), route.eligibleTopics());
        assertEquals(List.of(b), route.blockedTopics().getFirst().missingPrerequisiteIds());
        completed(b, true);
        route = routes.generate(owner, Set.of(), false);
        assertEquals(List.of(c), order(route));
        assertEquals(List.of(c), route.eligibleTopics());
        assertTrue(route.blockedTopics().isEmpty());
        assertEquals(List.of(a, b, c), order(routes.generate(owner, Set.of(), true)));
    }

    @Test
    void reportsInconsistentCompletionAfterReopeningFoundation() {
        long a = topic("Fundamentals");
        long b = topic("Loops");
        long c = topic("Arrays");
        prerequisites.create(owner, a, b);
        prerequisites.create(owner, b, c);
        completed(a, true);
        completed(b, true);
        completed(a, false);
        var route = routes.generate(owner, Set.of(), false);
        assertEquals(List.of(a, c), order(route));
        assertEquals(List.of(a), route.eligibleTopics());
        assertEquals(List.of(b), route.inconsistentCompletedTopics());
        assertEquals(c, route.blockedTopics().getFirst().topicId());
        assertEquals(List.of(a), route.blockedTopics().getFirst().missingPrerequisiteIds());
    }

    @Test
    void handlesEmptyGraphAndPrerequisiteRemoval() {
        assertTrue(routes.generate(owner, Set.of(), false).recommendedOrder().isEmpty());
        assertTrue(routes.validate(owner).valid());
        long a = topic("Fundamentals");
        long b = topic("Loops");
        prerequisites.create(owner, a, b);
        assertEquals(List.of(a), routes.generate(owner, Set.of(), false).eligibleTopics());
        prerequisites.delete(owner, a, b);
        assertEquals(List.of(a, b), routes.generate(owner, Set.of(), false).eligibleTopics());
        assertTrue(routes.graph(owner).edges().isEmpty());
        error("RESOURCE_NOT_FOUND", () -> prerequisites.delete(owner, a, b));
    }
}
