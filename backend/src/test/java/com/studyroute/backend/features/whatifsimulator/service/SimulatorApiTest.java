package com.studyroute.backend.features.whatifsimulator.service;

import static com.studyroute.backend.features.whatifsimulator.service.FakeSimulatorData.DAY;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import com.studyroute.backend.auth.config.SharedSecurityConfig;
import com.studyroute.backend.auth.controller.SharedAuthController;
import com.studyroute.backend.auth.controller.SharedAuthExceptionHandler;
import com.studyroute.backend.auth.repository.StudentRepository;
import com.studyroute.backend.auth.service.AuthService;
import com.studyroute.backend.common.model.Student;
import com.studyroute.backend.common.model.enums.ScheduleStatus;
import com.studyroute.backend.features.whatifsimulator.controller.SimulationController;
import com.studyroute.backend.features.whatifsimulator.controller.SimulatorExceptionHandler;
import com.studyroute.backend.features.whatifsimulator.controller.StudyAvailabilityController;
import com.studyroute.backend.features.whatifsimulator.controller.StudyScheduleController;
import com.studyroute.backend.features.whatifsimulator.controller.StudySessionController;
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

/**
 * Real simulator controllers, services, exception handler and shared security filters over in-memory data.
 * Same setup as SharedProgressApiTest: no JDBC or database connection. Registered students get IDs 1 and 2,
 * which match FakeSimulatorData.STUDENT and FakeSimulatorData.OTHER.
 */
@SpringJUnitWebConfig(SimulatorApiTest.TestConfig.class)
class SimulatorApiTest {
    private static final String BASE = "/api/v1";
    private static final String HEADER = "X-CSRF-TOKEN";
    private static final String PASSWORD = "ApiTestPassword@2026";
    @Autowired WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") Filter security;
    @Autowired StudentRepository students;
    @Autowired FakeSimulatorData data;
    private MockMvc mvc;

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import({SharedSecurityConfig.class, SharedAuthController.class, SharedAuthExceptionHandler.class,
            StudyAvailabilityController.class, StudyScheduleController.class, StudySessionController.class,
            SimulationController.class, SimulatorExceptionHandler.class})
    static class TestConfig {
        @Bean FakeSimulatorData simulatorData() { return new FakeSimulatorData(); }
        @Bean StudyAvailabilityService availabilityService(FakeSimulatorData d) { return d.availabilityService; }
        @Bean StudyScheduleService scheduleService(FakeSimulatorData d) { return d.scheduleService; }
        @Bean SimulationService simulationService(FakeSimulatorData d) { return d.simulationService; }
        @Bean StudentRepository students() { return new FakeStudents(); }
        @Bean LocalValidatorFactoryBean authValidator() { return new LocalValidatorFactoryBean(); }
        @Bean AuthService authService(StudentRepository students, @Qualifier("authValidator") Validator validator) {
            return new AuthService(students, new BCryptPasswordEncoder(4), validator);
        }
    }

    @BeforeEach void setup() {
        ((FakeStudents) students).reset();
        data.reset();
        data.topic(FakeSimulatorData.STUDENT, 101, 60);
        data.topic(FakeSimulatorData.STUDENT, 102, 60);
        data.edge(FakeSimulatorData.STUDENT, 101, 102);
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
    }

    // ---------- session helpers (same flow as the shared API tests) ----------

    private record Session(MockHttpSession session, String token) {}

    private Session csrf(MockHttpSession existing) throws Exception {
        var request = get(BASE + "/auth/csrf");
        if (existing != null) request.session(existing);
        MvcResult result = mvc.perform(request).andExpect(status().isOk()).andReturn();
        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
        return new Session((MockHttpSession) result.getRequest().getSession(false), token);
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Session s, String body) {
        return request.session(s.session()).header(HEADER, s.token()).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private MockHttpServletRequestBuilder write(MockHttpServletRequestBuilder request, Session s) {
        return request.session(s.session()).header(HEADER, s.token());
    }

    private Session signedIn() throws Exception {
        Session s = csrf(null);
        String email = "sim-" + UUID.randomUUID() + "@example.invalid";
        mvc.perform(json(post(BASE + "/auth/register"), s, "{\"fullName\":\"Simulator Student\",\"email\":\"" + email
                + "\",\"password\":\"" + PASSWORD + "\",\"timezone\":\"Asia/Colombo\"}")).andExpect(status().isCreated());
        MvcResult login = mvc.perform(json(post(BASE + "/auth/login"), s,
                "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}")).andExpect(status().isOk()).andReturn();
        return csrf((MockHttpSession) login.getRequest().getSession(false));
    }

    private static long id(MvcResult result, String path) throws Exception {
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), path)).longValue();
    }

    private String availability(int start, int end) {
        return "{\"availableDate\":\"" + DAY + "\",\"startMinute\":" + start + ",\"endMinute\":" + end + ",\"preferred\":true}";
    }

    // ---------- security ----------

    @Test void anonymousRequestsAreRejected() throws Exception {
        for (String path : new String[]{"/study-availability", "/study-schedules", "/simulations"}) {
            mvc.perform(get(BASE + path)).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("AUTHENTICATION_REQUIRED"));
        }
    }

    @Test void writesWithoutCsrfAreRejected() throws Exception {
        Session s = signedIn();
        mvc.perform(post(BASE + "/study-availability").session(s.session()).contentType(MediaType.APPLICATION_JSON)
                        .content(availability(1080, 1200)))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error.code").value("CSRF_VALIDATION_FAILED"));
        assertTrue(data.availability.isEmpty());
    }

    // ---------- availability ----------

    @Test void availabilityCreateConflictAndValidation() throws Exception {
        Session s = signedIn();
        mvc.perform(json(post(BASE + "/study-availability"), s, availability(1080, 1200)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.availableMinutes").value(120));
        mvc.perform(json(post(BASE + "/study-availability"), s, availability(1140, 1260)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("AVAILABILITY_CONFLICT"));
        mvc.perform(json(post(BASE + "/study-availability"), s, availability(1200, 1100)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.details[0].field").value("endMinute"));
        mvc.perform(json(post(BASE + "/study-availability"), s, "{not json"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        mvc.perform(get(BASE + "/simulations/abc").session(s.session()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    // ---------- full what-if flow ----------

    @Test void scheduleAndSimulationLifecycleOverHttp() throws Exception {
        Session s = signedIn();
        mvc.perform(json(post(BASE + "/study-availability"), s, availability(1080, 1200))).andExpect(status().isCreated());
        data.availability(FakeSimulatorData.STUDENT, 1, 1080, 1200, true);   // second evening, Dec 2

        MvcResult generated = mvc.perform(json(post(BASE + "/study-schedules/generate"), s,
                        "{\"scheduleName\":\"Week 1\",\"startDate\":\"" + DAY + "\",\"endDate\":\"" + DAY.plusDays(6) + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.scheduleStatus").value("DRAFT"))
                .andExpect(jsonPath("$.data.sessions.length()").value(2))
                .andReturn();
        long scheduleId = id(generated, "$.data.scheduleId");
        long firstSession = id(generated, "$.data.sessions[0].sessionId");

        mvc.perform(json(patch(BASE + "/study-schedules/" + scheduleId + "/status"), s,
                        "{\"scheduleStatus\":\"ACTIVE\",\"expectedVersion\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.scheduleStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.data.version").value(2));

        MvcResult created = mvc.perform(json(post(BASE + "/simulations"), s,
                        "{\"baseScheduleId\":" + scheduleId + ",\"baseScheduleVersion\":2,\"scenarioName\":\"Missed\","
                                + "\"scenarioType\":\"MISSED_SESSION\",\"changes\":{\"missedSessionIds\":[" + firstSession + "]}}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.scenarioStatus").value("DRAFT"))
                .andExpect(jsonPath("$.data.requiresAcademicConfirmation").value(true))
                .andReturn();
        long scenarioId = id(created, "$.data.scenarioId");

        mvc.perform(write(post(BASE + "/simulations/" + scenarioId + "/generate"), s))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scenarioStatus").value("GENERATED"))
                .andExpect(jsonPath("$.data.simulatedSessions[0].changeReason").value("Rescheduled due to missed session"));
        mvc.perform(get(BASE + "/simulations/" + scenarioId + "/comparison").session(s.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applied").value(false))
                .andExpect(jsonPath("$.data.differences.rescheduledSessions").value(2));

        // Accept is refused without explicit confirmation and with a wrong version; nothing changes.
        mvc.perform(json(post(BASE + "/simulations/" + scenarioId + "/accept"), s,
                        "{\"expectedBaseScheduleVersion\":2,\"confirmAcademicChanges\":false}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        mvc.perform(json(post(BASE + "/simulations/" + scenarioId + "/accept"), s,
                        "{\"expectedBaseScheduleVersion\":1,\"confirmAcademicChanges\":true}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("STALE_SIMULATION"));
        assertEquals(ScheduleStatus.ACTIVE, data.schedules.get(scheduleId).scheduleStatus());

        MvcResult accepted = mvc.perform(json(post(BASE + "/simulations/" + scenarioId + "/accept"), s,
                        "{\"expectedBaseScheduleVersion\":2,\"confirmAcademicChanges\":true}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.data.scenarioStatus").value("ACCEPTED"))
                .andReturn();
        long revised = id(accepted, "$.data.acceptedScheduleId");
        mvc.perform(get(BASE + "/study-schedules/active").session(s.session()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.scheduleId").value(revised));
        mvc.perform(get(BASE + "/study-schedules/" + scheduleId).session(s.session()))
                .andExpect(jsonPath("$.data.scheduleStatus").value("ARCHIVED"));
        mvc.perform(write(post(BASE + "/simulations/" + scenarioId + "/discard"), s))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("INVALID_STATE_TRANSITION"));
    }

    @Test void discardReturnsNoContentAndOtherStudentsGetNotFound() throws Exception {
        Session owner = signedIn();
        Session other = signedIn();
        mvc.perform(json(post(BASE + "/study-availability"), owner, availability(1080, 1200))).andExpect(status().isCreated());
        MvcResult generated = mvc.perform(json(post(BASE + "/study-schedules/generate"), owner,
                        "{\"scheduleName\":\"Week 1\",\"startDate\":\"" + DAY + "\",\"endDate\":\"" + DAY.plusDays(6) + "\"}"))
                .andExpect(status().isCreated()).andReturn();
        long scheduleId = id(generated, "$.data.scheduleId");
        long sessionId = id(generated, "$.data.sessions[0].sessionId");
        MvcResult created = mvc.perform(json(post(BASE + "/simulations"), owner,
                        "{\"baseScheduleId\":" + scheduleId + ",\"baseScheduleVersion\":1,\"scenarioName\":\"Missed\","
                                + "\"scenarioType\":\"MISSED_SESSION\",\"changes\":{\"missedSessionIds\":[" + sessionId + "]}}"))
                .andExpect(status().isCreated()).andReturn();
        long scenarioId = id(created, "$.data.scenarioId");

        mvc.perform(get(BASE + "/simulations/" + scenarioId).session(other.session()))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));
        mvc.perform(get(BASE + "/study-schedules/" + scheduleId + "/sessions").session(other.session()))
                .andExpect(status().isNotFound());
        mvc.perform(write(post(BASE + "/simulations/" + scenarioId + "/discard"), other)).andExpect(status().isNotFound());

        mvc.perform(write(post(BASE + "/simulations/" + scenarioId + "/discard"), owner)).andExpect(status().isNoContent());
        assertEquals("DISCARDED", data.scenarios.get(scenarioId).scenarioStatus().name());
    }

    // ---------- fake students (same as SharedProgressApiTest) ----------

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
