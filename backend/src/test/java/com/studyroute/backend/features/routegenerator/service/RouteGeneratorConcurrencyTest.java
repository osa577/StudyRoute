package com.studyroute.backend.features.routegenerator.service;

import com.studyroute.backend.features.routegenerator.repository.TopicPrerequisiteRepository;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;

/** Local MariaDB only. Separate worker threads invoke the transactional Spring service proxy. */
@SpringBootTest
class RouteGeneratorConcurrencyTest {
    private static final int ROUNDS = 5;
    private static final String ACCEPTED = "ACCEPTED";
    @Autowired JdbcTemplate jdbc;
    @Autowired SubjectService subjects;
    @Autowired TopicService topics;
    @Autowired TopicPrerequisiteService prerequisites;
    @Autowired TopicPrerequisiteRepository edges;
    @Autowired LearningRouteService routes;

    private final String email = "route-concurrency-" + UUID.randomUUID() + "@example.invalid";
    private boolean verifiedDatabase;
    private boolean workersStopped = true;
    private long owner;
    private long subject;
    private int topicSequence;

    private record Edge(long required, long dependent) {}

    @BeforeEach
    void setup() {
        Boolean local = jdbc.execute((ConnectionCallback<Boolean>) connection -> {
            String url = connection.getMetaData().getURL();
            return url != null && url.matches("jdbc:(?:mariadb|mysql)://(?:localhost|127\\.0\\.0\\.1|\\[::1\\])(?::[0-9]+)?/studyroute(?:\\?.*)?");
        });
        assertTrue(Boolean.TRUE.equals(local), "Use only a loopback StudyRoute development database");
        assertEquals("studyroute", jdbc.queryForObject("SELECT DATABASE()", String.class));
        verifiedDatabase = true;
        LocalDateTime utc = LocalDateTime.now(ZoneOffset.UTC);
        jdbc.update("INSERT INTO students (full_name, email, password_hash, timezone, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?)",
                "Route Concurrency Test", email, "!TEST_ACCOUNT_NO_LOGIN!", "Asia/Colombo", utc, utc);
        owner = jdbc.queryForObject("SELECT student_id FROM students WHERE email = ?", Long.class, email);
        subject = subjects.create(owner, "Concurrency test", null).subjectId();
    }

    @AfterEach
    void cleanup() {
        // Never delete fixture rows while a timed-out worker may still be using them.
        if (!verifiedDatabase || !workersStopped) return;
        for (long id : jdbc.queryForList("SELECT student_id FROM students WHERE email = ?", Long.class, email)) {
            jdbc.update("DELETE FROM topic_prerequisites WHERE student_id = ?", id);
            jdbc.update("DELETE FROM topic_progress WHERE student_id = ?", id);
            jdbc.update("DELETE FROM topics WHERE student_id = ?", id);
            jdbc.update("DELETE FROM subjects WHERE student_id = ?", id);
            jdbc.update("DELETE FROM students WHERE student_id = ? AND email = ?", id, email);
        }
    }

    private long topic() {
        return topics.create(owner, subject, "Topic " + (++topicSequence), null, 30).topicId();
    }

    private List<String> race(List<Edge> requested) throws Exception {
        var ready = new CountDownLatch(requested.size());
        var start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(requested.size(), r -> {
            Thread thread = new Thread(r, "route-concurrency-test");
            thread.setDaemon(true);
            return thread;
        });
        List<Future<String>> futures = new ArrayList<>();
        workersStopped = false;
        try {
            for (Edge edge : requested) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) throw new TimeoutException("Start gate timed out");
                    try {
                        prerequisites.create(owner, edge.required(), edge.dependent());
                        return ACCEPTED;
                    } catch (RouteServiceException ex) {
                        return ex.getCode();
                    }
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "Workers did not reach start gate");
            start.countDown();
            List<String> outcomes = new ArrayList<>();
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
            for (Future<String> future : futures) {
                outcomes.add(future.get(Math.max(1, deadline - System.nanoTime()), TimeUnit.NANOSECONDS));
            }
            return outcomes;
        } finally {
            start.countDown();
            futures.forEach(f -> f.cancel(true));
            executor.shutdownNow();
            workersStopped = executor.awaitTermination(35, TimeUnit.SECONDS);
            assertTrue(workersStopped, "Worker still running; fixture cleanup skipped for safety");
        }
    }

    private void verify(List<Edge> requested, long accepted, String expectedRejection) throws Exception {
        int before = edges.findAllByStudentId(owner).size();
        List<String> outcomes = race(requested);
        assertEquals(accepted, outcomes.stream().filter(ACCEPTED::equals).count(), outcomes.toString());
        if (expectedRejection != null) {
            assertEquals(requested.size() - accepted, outcomes.stream().filter(expectedRejection::equals).count(), outcomes.toString());
        }
        assertEquals(before + accepted, edges.findAllByStudentId(owner).size(), "Committed edge count");
        // A rejected duplicate may share an edge with a successful request; distinct rejected edges must not exist.
        for (int i = 0; i < requested.size(); i++) {
            Edge edge = requested.get(i);
            boolean shouldExist = false;
            for (int j = 0; j < requested.size(); j++) {
                if (edge.equals(requested.get(j)) && ACCEPTED.equals(outcomes.get(j))) shouldExist = true;
            }
            assertEquals(shouldExist, edges.exists(owner, edge.required(), edge.dependent()), "Persisted edge: " + edge);
        }
        assertTrue(routes.validate(owner).valid(), "Committed graph must remain acyclic");
    }

    @Test
    void rejectsOneOfTwoOppositeEdges() throws Exception {
        for (int i = 0; i < ROUNDS; i++) {
            long a = topic(), b = topic();
            verify(List.of(new Edge(a, b), new Edge(b, a)), 1, "CIRCULAR_DEPENDENCY");
        }
    }

    @Test
    void rejectsOneOfTwoIdenticalEdges() throws Exception {
        for (int i = 0; i < ROUNDS; i++) {
            long a = topic(), b = topic();
            verify(List.of(new Edge(a, b), new Edge(a, b)), 1, "DUPLICATE_RESOURCE");
        }
    }

    @Test
    void rejectsClosingEdgeOfThreeWayCycle() throws Exception {
        for (int i = 0; i < ROUNDS; i++) {
            long a = topic(), b = topic(), c = topic();
            verify(List.of(new Edge(a, b), new Edge(b, c), new Edge(c, a)), 2, "CIRCULAR_DEPENDENCY");
        }
    }

    @Test
    void acceptsBothIndependentEdges() throws Exception {
        for (int i = 0; i < ROUNDS; i++) {
            long a = topic(), b = topic(), c = topic(), d = topic();
            verify(List.of(new Edge(a, b), new Edge(c, d)), 2, null);
        }
    }
}
