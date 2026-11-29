package com.studyroute.backend.features.routegenerator.controller;

import com.studyroute.backend.features.routegenerator.service.SubjectService;
import com.studyroute.backend.features.routegenerator.service.TopicService;
import com.studyroute.backend.features.routegenerator.service.TopicPrerequisiteService;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import jakarta.servlet.Filter;
import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.nullValue;

/** Exercises the real MVC configuration, services and local MariaDB repositories.
 * Mock sessions exist only inside tests. No HTTP login bypass is provided.
 * Run only on the local development database, not a shared or production server.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
class RouteGeneratorApiTest {
    @Autowired WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") Filter security;
    @Autowired JdbcTemplate jdbc;
    @Autowired SubjectService subjects;
    @Autowired TopicService topics;
    @Autowired TopicPrerequisiteService prerequisites;

    private final String fixture = "route-api-" + UUID.randomUUID();
    private static final String CSRF_HEADER = "X-CSRF-TOKEN";
    private String csrf, otherCsrf;
    private boolean verifiedDatabase;
    private MockMvc mvc;
    private MockHttpSession ownerSession;
    private MockHttpSession otherSession;
    private long owner, other, subject;
    private static final String BASE = "/api/v1";

    @BeforeEach
    void setup() throws Exception {
        assertEquals("studyroute", jdbc.queryForObject("SELECT DATABASE()", String.class),
                "Run only against the local StudyRoute development database");
        verifiedDatabase = true;
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        owner = createStudent(fixture + "-owner@example.invalid");
        other = createStudent(fixture + "-other@example.invalid");
        subject = subjects.create(owner, "Programming", null).subjectId();
        ownerSession = session(owner);
        otherSession = session(other);
        csrf = csrf(ownerSession);
        otherCsrf = csrf(otherSession);
    }

    private long createStudent(String email) {
        var utc = LocalDateTime.now(ZoneOffset.UTC);
        jdbc.update("INSERT INTO students (full_name, email, password_hash, timezone, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?)",
                "Route API Test", email, "!TEST_ACCOUNT_NO_LOGIN!", "Asia/Colombo", utc, utc);
        return jdbc.queryForObject("SELECT student_id FROM students WHERE email = ?", Long.class, email);
    }
    private MockHttpSession session(long studentId) {
        var session = new MockHttpSession(context.getServletContext());
        var securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(studentId, null,
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))));
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, securityContext);
        return session;
    }
    private String csrf(MockHttpSession session) throws Exception {
        var result = mvc.perform(get(BASE + "/auth/csrf").session(session))
                .andExpect(status().isOk()).andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }
    private MockHttpServletRequestBuilder write(MockHttpServletRequestBuilder request) {
        return request.session(ownerSession).header(CSRF_HEADER, csrf);
    }
    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return write(request).contentType(MediaType.APPLICATION_JSON).content(body);
    }
    private long topic(String name) { return topics.create(owner, subject, name, null, 60).topicId(); }
    private String edge(long a, long b) {
        return "{\"prerequisiteTopicId\":" + a + ",\"dependentTopicId\":" + b + "}";
    }
    private String generate(boolean includeCompleted) {
        return "{\"subjectIds\":[],\"includeCompleted\":" + includeCompleted + "}";
    }
    private void complete(long id) {
        var utc = LocalDateTime.now(ZoneOffset.UTC);
        jdbc.update("INSERT INTO topic_progress (student_id, topic_id, completion_status, confidence_level, completed_at, updated_at) VALUES (?, ?, 'COMPLETED', 85, ?, ?)", owner, id, utc, utc);
    }

    @AfterEach
    void cleanup() {
        if (!verifiedDatabase) return;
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

    @Test
    void rejectsUnauthenticatedRequestsEvenWithSuppliedStudentId() throws Exception {
        mvc.perform(get(BASE + "/subjects").param("studentId", Long.toString(owner)))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("AUTHENTICATION_REQUIRED"));
        var anonymous = new MockHttpSession(context.getServletContext());
        mvc.perform(post(BASE + "/subjects").session(anonymous).header(CSRF_HEADER, csrf(anonymous))
                .contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void rejectsMissingAndIncorrectCsrfTokens() throws Exception {
        String body = "{\"subjectName\":\"Blocked\"}";
        mvc.perform(post(BASE + "/subjects").session(ownerSession).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error.code").value("CSRF_VALIDATION_FAILED"));
        mvc.perform(post(BASE + "/subjects").session(ownerSession).header(CSRF_HEADER, "incorrect")
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        assertEquals(1, subjects.findAll(owner).size());
    }
    @Test
    void subjectCrud() throws Exception {
        var result = mvc.perform(json(post(BASE + "/subjects"), "{\"subjectName\":\"Algorithms\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.subjectName").value("Algorithms"))
                .andExpect(jsonPath("$.data.studentId").doesNotExist()).andReturn();
        long id = subjects.findAll(owner).stream().filter(s -> s.subjectName().equals("Algorithms")).findFirst().orElseThrow().subjectId();
        assertEquals(BASE + "/subjects/" + id, result.getResponse().getHeader("Location"));
        mvc.perform(get(BASE + "/subjects").session(ownerSession)).andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(2));
        mvc.perform(get(BASE + "/subjects/{id}", id).session(ownerSession)).andExpect(status().isOk()).andExpect(jsonPath("$.data.subjectName").value("Algorithms"));
        mvc.perform(json(put(BASE + "/subjects/{id}", id), "{\"subjectName\":\"Advanced Algorithms\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.subjectName").value("Advanced Algorithms"));
        mvc.perform(write(delete(BASE + "/subjects/{id}", id))).andExpect(status().isNoContent()).andExpect(content().string(""));
        mvc.perform(get(BASE + "/subjects/{id}", id).session(ownerSession)).andExpect(status().isNotFound());
    }
    @Test
    void topicCrudAndMissingProgressDefaults() throws Exception {
        mvc.perform(json(post(BASE + "/subjects/{id}/topics", subject), "{\"topicName\":\"Arrays\",\"estimatedMinutes\":60}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.completionStatus").value("NOT_STARTED"))
                .andExpect(jsonPath("$.data.confidenceLevel").value(nullValue()));
        long id = topics.findBySubject(owner, subject).getFirst().topicId();
        mvc.perform(get(BASE + "/topics").session(ownerSession)).andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));
        mvc.perform(get(BASE + "/subjects/{id}/topics", subject).session(ownerSession)).andExpect(status().isOk()).andExpect(jsonPath("$.data[0].topicName").value("Arrays"));
        mvc.perform(get(BASE + "/topics/{id}", id).session(ownerSession)).andExpect(status().isOk()).andExpect(jsonPath("$.data.topicName").value("Arrays"));
        mvc.perform(json(put(BASE + "/topics/{id}", id), "{\"topicName\":\"Advanced Arrays\",\"estimatedMinutes\":90}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.estimatedMinutes").value(90));
        mvc.perform(write(delete(BASE + "/topics/{id}", id))).andExpect(status().isNoContent());
        assertTrue(topics.findAll(owner).isEmpty());
    }
    @Test
    void rejectsInvalidAndMalformedRequests() throws Exception {
        mvc.perform(json(post(BASE + "/subjects"), "{\"subjectName\":\" \"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        mvc.perform(json(post(BASE + "/subjects/{id}/topics", subject), "{\"topicName\":\"Invalid\",\"estimatedMinutes\":-10}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        mvc.perform(json(post(BASE + "/subjects"), "{")).andExpect(status().isBadRequest());
        mvc.perform(get(BASE + "/topics/not-a-number").session(ownerSession)).andExpect(status().isBadRequest());
    }
    @Test
    void rejectsDuplicateAndReferencedResources() throws Exception {
        mvc.perform(json(post(BASE + "/subjects"), "{\"subjectName\":\"Programming\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("DUPLICATE_RESOURCE"));
        topic("Arrays");
        mvc.perform(write(delete(BASE + "/subjects/{id}", subject))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("RESOURCE_IN_USE"));
    }
    @Test
    void isolatesStudentData() throws Exception {
        long id = topic("Private topic");
        mvc.perform(get(BASE + "/topics/{id}", id).session(otherSession)).andExpect(status().isNotFound());
        mvc.perform(get(BASE + "/subjects/{id}", subject).session(otherSession)).andExpect(status().isNotFound());
        mvc.perform(get(BASE + "/topics").session(otherSession).param("studentId", Long.toString(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(0));
        mvc.perform(delete(BASE + "/topics/{id}", id).session(otherSession).header(CSRF_HEADER, otherCsrf))
                .andExpect(status().isNotFound());
        assertEquals("Private topic", topics.findById(owner, id).topicName());
    }
    @Test
    void prerequisiteEndpointsAndCycleRejection() throws Exception {
        long a = topic("Fundamentals"), b = topic("Loops"), c = topic("Arrays");
        mvc.perform(json(post(BASE + "/prerequisites"), edge(a,b))).andExpect(status().isCreated());
        mvc.perform(json(post(BASE + "/prerequisites"), edge(b,c))).andExpect(status().isCreated());
        mvc.perform(json(post(BASE + "/prerequisites"), edge(c,a))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CIRCULAR_DEPENDENCY"))
                .andExpect(jsonPath("$.error.details[0].cycleTopicIds.length()").value(4));
        mvc.perform(get(BASE + "/prerequisites").session(ownerSession)).andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(2));
        mvc.perform(get(BASE + "/topics/{id}/prerequisites", b).session(ownerSession)).andExpect(status().isOk()).andExpect(jsonPath("$.data[0].prerequisiteTopicId").value(a));
        mvc.perform(get(BASE + "/topics/{id}/dependents", b).session(ownerSession)).andExpect(status().isOk()).andExpect(jsonPath("$.data[0].dependentTopicId").value(c));
        assertEquals(2, prerequisites.findAll(owner).size());
        mvc.perform(write(delete(BASE + "/prerequisites/{a}/{b}", b,c))).andExpect(status().isNoContent());
        assertEquals(1, prerequisites.findAll(owner).size());
    }
    @Test
    void generatesProgressAwareRoutes() throws Exception {
        long a = topic("Fundamentals"), b = topic("Loops"), c = topic("Arrays");
        prerequisites.create(owner,a,b); prerequisites.create(owner,b,c); complete(a);
        mvc.perform(json(post(BASE + "/learning-routes/generate"), generate(false)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.valid").value(true))
                .andExpect(jsonPath("$.data.totalTopics").value(3)).andExpect(jsonPath("$.data.completedTopics").value(1))
                .andExpect(jsonPath("$.data.recommendedOrder.length()").value(2))
                .andExpect(jsonPath("$.data.recommendedOrder[0].topicId").value(b))
                .andExpect(jsonPath("$.data.recommendedOrder[1].topicId").value(c));
        mvc.perform(json(post(BASE + "/learning-routes/generate"), generate(true))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recommendedOrder.length()").value(3));
        mvc.perform(get(BASE + "/topics/{id}", a).session(ownerSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completionStatus").value("COMPLETED")).andExpect(jsonPath("$.data.confidenceLevel").value(85));
    }
    @Test
    void exposesGraphEligibilityAndBlockedReasons() throws Exception {
        long a = topic("Fundamentals"), b = topic("Arrays"); prerequisites.create(owner,a,b);
        mvc.perform(get(BASE + "/learning-routes/graph").session(ownerSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nodes.length()").value(2)).andExpect(jsonPath("$.data.edges[0].dependentTopicId").value(b));
        mvc.perform(get(BASE + "/learning-routes/validate").session(ownerSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hasCycle").value(false));
        mvc.perform(get(BASE + "/learning-routes/eligible-topics").session(ownerSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0]").value(a));
        mvc.perform(get(BASE + "/learning-routes/blocked-topics").session(ownerSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].topicId").value(b)).andExpect(jsonPath("$.data[0].missingPrerequisiteIds[0]").value(a));
    }
    @Test
    void rejectsForeignSubjectScope() throws Exception {
        long foreign = subjects.create(other,"Other",null).subjectId();
        mvc.perform(json(post(BASE + "/learning-routes/generate"), "{\"subjectIds\":["+foreign+"],\"includeCompleted\":false}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));
    }
    @Test
    void returnsEmptyRouteForEmptyGraph() throws Exception {
        mvc.perform(json(post(BASE + "/learning-routes/generate"), generate(false))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalTopics").value(0)).andExpect(jsonPath("$.data.recommendedOrder.length()").value(0));
    }
}
