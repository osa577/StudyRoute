package com.studyroute.backend.common.controller;

import com.studyroute.backend.auth.controller.SharedAuthController;
import com.studyroute.backend.auth.controller.SharedAuthExceptionHandler;
import com.studyroute.backend.common.model.TopicProgress;
import com.studyroute.backend.common.model.enums.CompletionStatus;
import com.studyroute.backend.common.repository.TopicProgressRepository;
import com.studyroute.backend.common.service.ProgressService;
import static com.studyroute.backend.common.model.enums.CompletionStatus.*;
import static org.hamcrest.Matchers.nullValue;

import com.jayway.jsonpath.JsonPath;
import com.studyroute.backend.auth.config.SharedSecurityConfig;
import com.studyroute.backend.auth.repository.StudentRepository;
import com.studyroute.backend.auth.service.AuthService;
import com.studyroute.backend.common.model.Student;
import jakarta.servlet.Filter;
import jakarta.validation.Validator;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Real controllers, services and security filters with test-only repositories. No JDBC or database connection. */
@SpringJUnitWebConfig(SharedProgressApiTest.TestConfig.class)
class SharedProgressApiTest {
    private static final String BASE = "/api/v1";
    private static final String OLD = "ApiTestPassword@2026";
    private static final String TOPIC = BASE + "/topics/10/progress";
    private static final String FOREIGN = BASE + "/topics/20/progress";
    private static final String SUBJECT = BASE + "/progress/subjects/100";
    private static final String OVERALL = BASE + "/progress/overall";
    private static final String HEADER = "X-CSRF-TOKEN";
    @Autowired WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") Filter security;
    @Autowired StudentRepository students;
    @Autowired TopicProgressRepository progressRepository;
    private MockMvc mvc;

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import({SharedSecurityConfig.class, SharedAuthController.class, SharedAuthExceptionHandler.class,
            SharedProgressController.class, SharedProgressExceptionHandler.class})
    static class TestConfig {
        @Bean TopicProgressRepository progressRepository() { return new FakeProgress(); }
        @Bean ProgressService progressService(TopicProgressRepository repository) { return new ProgressService(repository); }
        @Bean StudentRepository students() { return new FakeStudents(); }
        @Bean LocalValidatorFactoryBean authValidator() { return new LocalValidatorFactoryBean(); }
        @Bean AuthService authService(StudentRepository students,
                @Qualifier("authValidator") Validator validator) {
            // Fast test encoder. Production cost 12 is checked in AuthServiceTest.
            return new AuthService(students, new BCryptPasswordEncoder(4), validator);
        }
    }

    @BeforeEach void setup() {
        ((FakeStudents) students).reset();
        ((FakeProgress) progressRepository).rows.clear();
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
    }

    private record Session(MockHttpSession session, String token) {}
    private record Account(String email, Session session) {}
    private String email() { return "api-" + UUID.randomUUID() + "@example.invalid"; }
    private Session csrf(MockHttpSession existing) throws Exception {
        var request = get(BASE + "/auth/csrf");
        if (existing != null) request.session(existing);
        MvcResult result = mvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.headerName").value(HEADER))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn();
        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
        assertNotNull(token);
        assertFalse(token.isBlank());
        var session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(session);
        return new Session(session, token);
    }
    private MockHttpServletRequestBuilder write(MockHttpServletRequestBuilder request, Session s) {
        return request.session(s.session()).header(HEADER, s.token());
    }
    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Session s, String body) {
        return write(request, s).contentType(MediaType.APPLICATION_JSON).content(body);
    }
    private String registration(String email) {
        return "{\"fullName\":\"API Test Student\",\"email\":\"" + email
                + "\",\"password\":\"" + OLD + "\",\"timezone\":\"Asia/Colombo\"}";
    }
    private String credentials(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }
    private Account register() throws Exception {
        Session s = csrf(null);
        String email = email();
        mvc.perform(json(post(BASE + "/auth/register"), s, registration(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.email").value(email))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.data.password").doesNotExist());
        return new Account(email, s);
    }
    private Session login(Account a, String password) throws Exception {
        MockHttpSession old = a.session().session();
        String oldId = old.getId();
        MvcResult result = mvc.perform(json(post(BASE + "/auth/login"), a.session(), credentials(a.email(), password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(a.email()))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist())
                .andReturn();
        var next = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(next);
        assertTrue(old.isInvalid(), "Pre-login session must be invalidated");
        assertNotEquals(oldId, next.getId());
        return csrf(next);
    }
    private Session signedIn() throws Exception { return login(register(), OLD); }

    private void change(Session session, String path, String body) throws Exception {
        mvc.perform(json(patch(path), session, body)).andExpect(status().isOk());
    }

    @Test void anonymousReadsAreRejected() throws Exception {
        for (String path : new String[]{TOPIC, SUBJECT, OVERALL}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("AUTHENTICATION_REQUIRED"));
        }
    }

    @Test void anonymousWriteWithValidCsrfStillRequiresAuthentication() throws Exception {
        Session anonymous = csrf(null);
        mvc.perform(json(patch(TOPIC), anonymous, "{\"completionStatus\":\"COMPLETED\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test void missingAndInvalidCsrfRejected() throws Exception {
        Session a = signedIn();
        String body = "{\"completionStatus\":\"COMPLETED\"}";
        mvc.perform(patch(TOPIC).session(a.session()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error.code").value("CSRF_VALIDATION_FAILED"));
        mvc.perform(json(patch(TOPIC), new Session(a.session(), "invalid"), body))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error.code").value("CSRF_VALIDATION_FAILED"));
        assertTrue(((FakeProgress) progressRepository).rows.isEmpty());
    }

    @Test void missingProgressReturnsNotStarted() throws Exception {
        Session a = signedIn();
        mvc.perform(get(TOPIC).session(a.session())).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.topicId").value(10))
                .andExpect(jsonPath("$.data.completionStatus").value("NOT_STARTED"))
                .andExpect(jsonPath("$.data.confidenceLevel").value(nullValue()))
                .andExpect(jsonPath("$.data.completedAt").value(nullValue()));
    }

    @Test void patchPersistsCompletionAndConfidence() throws Exception {
        Session a = signedIn();
        mvc.perform(json(patch(TOPIC), a, "{\"completionStatus\":\"COMPLETED\",\"confidenceLevel\":85}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.completionStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.data.completedAt").isNotEmpty());
        mvc.perform(get(TOPIC).session(a.session())).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completionStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.data.confidenceLevel").value(85));
    }

    @Test void omittedAndExplicitNullConfidenceAreDistinct() throws Exception {
        Session a = signedIn();
        change(a, TOPIC, "{\"confidenceLevel\":70}");
        mvc.perform(json(patch(TOPIC), a, "{\"completionStatus\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.confidenceLevel").value(70));
        mvc.perform(json(patch(TOPIC), a, "{\"confidenceLevel\":null}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.confidenceLevel").value(nullValue()))
                .andExpect(jsonPath("$.data.completionStatus").value("IN_PROGRESS"));
    }

    @Test void invalidFieldsAndValuesRejectedWithoutWrite() throws Exception {
        Session a = signedIn();
        for (String body : new String[]{"{\"studentId\":2}", "{\"completionStatus\":null}",
                "{\"completionStatus\":\"DONE\"}", "{\"confidenceLevel\":-1}", "{\"confidenceLevel\":101}",
                "{\"confidenceLevel\":1.5}", "{\"confidenceLevel\":\"50\"}", "{\"confidenceLevel\":true}", "{"}) {
            mvc.perform(json(patch(TOPIC), a, body)).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        }
        assertTrue(((FakeProgress) progressRepository).rows.isEmpty());
    }

    @Test void invalidIdentifiersRejected() throws Exception {
        Session a = signedIn();
        for (String id : new String[]{"0", "-1", "abc", "9007199254740992"}) {
            mvc.perform(get(BASE + "/topics/" + id + "/progress").session(a.session()))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        }
    }

    @Test void foreignAndMissingResourcesCannotBeReadOrWritten() throws Exception {
        Session a = signedIn(), b = signedIn();
        change(b, FOREIGN, "{\"confidenceLevel\":42}");
        for (String path : new String[]{FOREIGN, BASE + "/topics/999/progress"}) {
            mvc.perform(get(path).session(a.session())).andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));
            mvc.perform(json(patch(path), a, "{\"confidenceLevel\":100}")).andExpect(status().isNotFound());
        }
        mvc.perform(get(BASE + "/progress/subjects/200").session(a.session())).andExpect(status().isNotFound());
        mvc.perform(get(FOREIGN).session(b.session())).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.confidenceLevel").value(42));
    }

    @Test void reopeningKeepsOtherTopicsCompleted() throws Exception {
        Session a = signedIn();
        String other = BASE + "/topics/11/progress";
        change(a, TOPIC, "{\"completionStatus\":\"COMPLETED\"}");
        change(a, other, "{\"completionStatus\":\"COMPLETED\"}");
        mvc.perform(json(patch(TOPIC), a, "{\"completionStatus\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.completedAt").value(nullValue()));
        mvc.perform(get(other).session(a.session())).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completionStatus").value("COMPLETED"));
    }

    @Test void subjectSummaryReflectsProgressChanges() throws Exception {
        Session a = signedIn();
        change(a, TOPIC, "{\"completionStatus\":\"COMPLETED\"}");
        mvc.perform(get(SUBJECT).session(a.session())).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subjectId").value(100))
                .andExpect(jsonPath("$.data.totalTopics").value(2))
                .andExpect(jsonPath("$.data.completedTopics").value(1))
                .andExpect(jsonPath("$.data.notStartedTopics").value(1))
                .andExpect(jsonPath("$.data.completionPercentage").value(50.0));
    }

    @Test void overallSummaryIsStudentScopedAndTopicWeighted() throws Exception {
        Session a = signedIn(), b = signedIn();
        change(a, TOPIC, "{\"completionStatus\":\"COMPLETED\"}");
        change(a, BASE + "/topics/11/progress", "{\"completionStatus\":\"IN_PROGRESS\"}");
        change(b, FOREIGN, "{\"completionStatus\":\"COMPLETED\"}");
        mvc.perform(get(OVERALL).session(a.session())).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalSubjects").value(2))
                .andExpect(jsonPath("$.data.totalTopics").value(3))
                .andExpect(jsonPath("$.data.completedTopics").value(1))
                .andExpect(jsonPath("$.data.inProgressTopics").value(1))
                .andExpect(jsonPath("$.data.notStartedTopics").value(1))
                .andExpect(jsonPath("$.data.completionPercentage").value(33.33));
        mvc.perform(get(OVERALL).session(b.session())).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalTopics").value(1))
                .andExpect(jsonPath("$.data.completionPercentage").value(100.0));
    }

    /** Fixture subject/topic ownership and in-memory progress; no transaction or SQL claims. */
    private static final class FakeProgress extends TopicProgressRepository {
        private final Map<Long, Long> owners = Map.of(10L, 1L, 11L, 1L, 12L, 1L, 20L, 2L);
        private final Map<Long, Long> subjects = Map.of(10L, 100L, 11L, 100L, 12L, 101L, 20L, 200L);
        private final Map<Long, TopicProgress> rows = new HashMap<>();
        FakeProgress() { super(null); }
        @Override public boolean topicExists(long studentId, long topicId) {
            return java.util.Objects.equals(owners.get(topicId), studentId);
        }
        @Override public boolean lockStudent(long id) { return id == 1 || id == 2; }
        @Override public boolean lockTopic(long id, long topic) { return topicExists(id, topic); }
        @Override public Optional<TopicProgress> findById(long id, long topic) {
            return Optional.ofNullable(rows.get(topic)).filter(row -> row.studentId() == id);
        }
        @Override public void save(TopicProgress row) {
            assertTrue(topicExists(row.studentId(), row.topicId()));
            rows.put(row.topicId(), row);
        }
        @Override public Optional<ProgressCounts> summarizeSubject(long id, long subject) {
            var topics = owners.keySet().stream().filter(t -> topicExists(id, t) && subjects.get(t) == subject).toList();
            return topics.isEmpty() ? Optional.empty() : Optional.of(counts(1, topics));
        }
        @Override public ProgressCounts summarizeOverall(long id) {
            var topics = owners.keySet().stream().filter(t -> topicExists(id, t)).toList();
            return counts(topics.stream().map(subjects::get).distinct().count(), topics);
        }
        private ProgressCounts counts(long subjectCount, java.util.List<Long> topics) {
            long completed = topics.stream().map(rows::get).filter(r -> r != null && r.completionStatus() == COMPLETED).count();
            long ongoing = topics.stream().map(rows::get).filter(r -> r != null && r.completionStatus() == IN_PROGRESS).count();
            return new ProgressCounts(subjectCount, topics.size(), completed, ongoing);
        }
    }

    private static final class FakeStudents extends StudentRepository {
        private final Map<Long, Student> profiles = new HashMap<>();
        private final Map<Long, String> hashes = new HashMap<>();
        private long nextId = 1;
        FakeStudents() { super(null); }
        synchronized void reset() { profiles.clear(); hashes.clear(); nextId = 1; }
        @Override public synchronized Optional<Student> findById(long id) { return Optional.ofNullable(profiles.get(id)); }
        @Override public synchronized Optional<Student> findByEmail(String email) {
            return profiles.values().stream().filter(s -> s.email().equals(email)).findFirst();
        }
        @Override public synchronized Optional<String> findPasswordHashById(long id) { return Optional.ofNullable(hashes.get(id)); }
        @Override public synchronized long create(String name, String email, String hash, String zone, Instant now) {
            if (findByEmail(email).isPresent()) throw new DuplicateKeyException("Synthetic duplicate");
            long id = nextId++;
            profiles.put(id, new Student(id, name, email, zone, now, now));
            hashes.put(id, hash);
            return id;
        }
        @Override public synchronized int updateProfile(long id, String name, String zone, Instant now) {
            Student s = profiles.get(id);
            if (s == null) return 0;
            profiles.put(id, new Student(id, name, s.email(), zone, s.createdAt(), now));
            return 1;
        }
        @Override public synchronized int updatePasswordHash(long id, String expected, String replacement, Instant now) {
            Student s = profiles.get(id);
            if (s == null || !expected.equals(hashes.get(id))) return 0;
            hashes.put(id, replacement);
            profiles.put(id, new Student(id, s.fullName(), s.email(), s.timezone(), s.createdAt(), now));
            return 1;
        }
    }
}
