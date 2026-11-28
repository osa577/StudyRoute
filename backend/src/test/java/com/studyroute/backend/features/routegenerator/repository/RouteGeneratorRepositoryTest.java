package com.studyroute.backend.features.routegenerator.repository;

import com.studyroute.backend.common.model.TopicPrerequisite;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/** Live MariaDB integration tests. Run against the local development database only. */
@SpringBootTest
@Transactional
class RouteGeneratorRepositoryTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired SubjectRepository subjects;
    @Autowired TopicRepository topics;
    @Autowired TopicPrerequisiteRepository prerequisites;

    private final Instant now = Instant.parse("2026-11-28T00:00:00Z");
    private long owner;
    private long other;
    private long subject;

    @BeforeEach
    void createFixtures() {
        owner = createStudent();
        other = createStudent();
        subject = subjects.create(owner, "Programming", "Test subject", now);
    }

    private long createStudent() {
        String email = "integration-" + UUID.randomUUID() + "@example.invalid";
        LocalDateTime utc = LocalDateTime.ofInstant(now, ZoneOffset.UTC);
        // A deliberately unusable credential; no actual account password is created.
        jdbc.update("INSERT INTO students (full_name, email, password_hash, timezone, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?)",
                "Repository Test Student", email, "!TEST_ACCOUNT_NO_LOGIN!", "Asia/Colombo", utc, utc);
        return jdbc.queryForObject("SELECT student_id FROM students WHERE email = ?", Long.class, email);
    }

    private long topic(String name) {
        return topics.create(owner, subject, name, null, 60, now);
    }

    @Test
    void subjectCrud() {
        assertTrue(subject > 0);
        var saved = subjects.findById(owner, subject).orElseThrow();
        assertEquals("Programming", saved.subjectName());
        assertEquals(now, saved.createdAt());
        assertEquals(1, subjects.findAllByStudentId(owner).size());
        assertEquals(1, subjects.update(owner, subject, "Java", "Updated", now.plusSeconds(60)));
        var updated = subjects.findById(owner, subject).orElseThrow();
        assertEquals("Java", updated.subjectName());
        assertEquals(now.plusSeconds(60), updated.updatedAt());
        assertEquals(1, subjects.delete(owner, subject));
        assertTrue(subjects.findById(owner, subject).isEmpty());
    }

    @Test
    void topicCrud() {
        long id = topic("Arrays");
        assertTrue(id > 0);
        var saved = topics.findById(owner, id).orElseThrow();
        assertEquals(subject, saved.subjectId());
        assertEquals(60, saved.estimatedMinutes());
        assertEquals(1, topics.findAllByStudentId(owner).size());
        assertEquals(1, topics.findAllBySubjectId(owner, subject).size());
        assertEquals(1, topics.update(owner, subject, id, "Advanced Arrays", "Updated", 90, now.plusSeconds(60)));
        assertEquals(90, topics.findById(owner, id).orElseThrow().estimatedMinutes());
        assertEquals(1, topics.delete(owner, id));
        assertTrue(topics.findById(owner, id).isEmpty());
    }

    @Test
    void prerequisiteCrudAcrossSubjects() {
        long a = topic("Fundamentals");
        long secondSubject = subjects.create(owner, "Algorithms", null, now);
        long b = topics.create(owner, secondSubject, "Graphs", null, 90, now);
        var edge = new TopicPrerequisite(owner, a, b, now);
        assertEquals(1, prerequisites.insertValidatedEdge(edge));
        assertTrue(prerequisites.exists(owner, a, b));
        assertEquals(edge, prerequisites.findPrerequisites(owner, b).getFirst());
        assertEquals(edge, prerequisites.findDependents(owner, a).getFirst());
        assertEquals(1, prerequisites.findAllByStudentId(owner).size());
        assertEquals(1, prerequisites.delete(owner, a, b));
        assertFalse(prerequisites.exists(owner, a, b));
    }

    @Test
    void isolatesStudents() {
        long a = topic("Fundamentals");
        long b = topic("Loops");
        prerequisites.insertValidatedEdge(new TopicPrerequisite(owner, a, b, now));
        assertTrue(subjects.findById(other, subject).isEmpty());
        assertTrue(topics.findById(other, a).isEmpty());
        assertTrue(topics.findAllBySubjectId(other, subject).isEmpty());
        assertTrue(prerequisites.findAllByStudentId(other).isEmpty());
        assertFalse(prerequisites.exists(other, a, b));
        assertEquals(0, subjects.update(other, subject, "Unauthorized", null, now));
        assertEquals(0, topics.update(other, subject, a, "Unauthorized", null, 10, now));
        assertEquals(0, prerequisites.delete(other, a, b));
        assertEquals(0, topics.delete(other, a));
        assertEquals(0, subjects.delete(other, subject));
        assertTrue(prerequisites.exists(owner, a, b));
        assertThrows(DataIntegrityViolationException.class,
                () -> topics.create(other, subject, "Invalid ownership", null, 60, now));
    }

    @Test
    void rejectsDuplicateAndInvalidRecords() {
        long a = topic("Fundamentals");
        long b = topic("Arrays");
        var edge = new TopicPrerequisite(owner, a, b, now);
        prerequisites.insertValidatedEdge(edge);
        assertThrows(DataIntegrityViolationException.class,
                () -> subjects.create(owner, "Programming", null, now));
        assertThrows(DataIntegrityViolationException.class, () -> topic("Fundamentals"));
        assertThrows(DataIntegrityViolationException.class, () -> prerequisites.insertValidatedEdge(edge));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("UPDATE topics SET estimated_minutes = 0 WHERE student_id = ? AND topic_id = ?", owner, a));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("INSERT INTO topic_prerequisites (student_id, prerequisite_topic_id, dependent_topic_id, created_at) VALUES (?, ?, ?, ?)",
                        owner, a, a, LocalDateTime.ofInstant(now, ZoneOffset.UTC)));
    }

    @Test
    void enforcesDeletionRules() {
        long a = topic("Fundamentals");
        long b = topic("Arrays");
        prerequisites.insertValidatedEdge(new TopicPrerequisite(owner, a, b, now));
        jdbc.update("INSERT INTO topic_progress (student_id, topic_id, updated_at) VALUES (?, ?, ?)",
                owner, a, LocalDateTime.ofInstant(now, ZoneOffset.UTC));
        assertThrows(DataIntegrityViolationException.class, () -> subjects.delete(owner, subject));
        assertEquals(1, topics.delete(owner, a));
        assertFalse(prerequisites.exists(owner, a, b));
        assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM topic_progress WHERE student_id = ? AND topic_id = ?", Long.class, owner, a).longValue());
        assertTrue(topics.findById(owner, b).isPresent());
        assertEquals(1, topics.delete(owner, b));
        assertEquals(1, subjects.delete(owner, subject));
    }
}
