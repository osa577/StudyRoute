package com.studyroute.backend.auth.controller;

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

/** Real MVC and security filters, with a test-only repository; no server or JDBC connection. */
@SpringJUnitWebConfig(SharedAuthApiTest.TestConfig.class)
class SharedAuthApiTest {
    private static final String BASE = "/api/v1";
    private static final String OLD = "ApiTestPassword@2026";
    private static final String NEW = "ApiTestChanged@2026";
    private static final String HEADER = "X-CSRF-TOKEN";
    @Autowired WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") Filter security;
    private MockMvc mvc;

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import({SharedSecurityConfig.class, SharedAuthController.class, SharedAuthExceptionHandler.class})
    static class TestConfig {
        @Bean StudentRepository students() { return new FakeStudents(); }
        @Bean LocalValidatorFactoryBean authValidator() { return new LocalValidatorFactoryBean(); }
        @Bean AuthService authService(StudentRepository students,
                @Qualifier("authValidator") Validator validator) {
            // Fast test encoder. Production cost 12 is checked in AuthServiceTest.
            return new AuthService(students, new BCryptPasswordEncoder(4), validator);
        }
    }

    @BeforeEach void setup() {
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
    private void unauthorized() throws Exception {
        mvc.perform(get(BASE + "/students/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTHENTICATION_REQUIRED"));
    }

    @Test void csrfEndpointCreatesSessionAndToken() throws Exception { csrf(null); }
    @Test void anonymousProfileRejected() throws Exception { unauthorized(); }
    @Test void missingAndInvalidCsrfRejected() throws Exception {
        Session s = csrf(null);
        var request = post(BASE + "/auth/login").session(s.session()).contentType(MediaType.APPLICATION_JSON)
                .content(credentials(email(), OLD));
        mvc.perform(request).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("CSRF_VALIDATION_FAILED"));
        mvc.perform(post(BASE + "/auth/register").session(s.session()).header(HEADER, "not-a-token")
                .contentType(MediaType.APPLICATION_JSON).content(registration(email())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("CSRF_VALIDATION_FAILED"));
    }
    @Test void registrationAndDuplicateEmail() throws Exception {
        Account a = register();
        mvc.perform(json(post(BASE + "/auth/register"), a.session(), registration(a.email())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE_RESOURCE"));
    }
    @Test void invalidRegistrationAndMalformedJsonRejected() throws Exception {
        Session s = csrf(null);
        mvc.perform(json(post(BASE + "/auth/register"), s, registration(email()).replace(OLD, "short")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        mvc.perform(json(post(BASE + "/auth/register"), s, "{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }
    @Test void loginRotatesSessionAndPersistsIdentity() throws Exception {
        Account a = register();
        Session authenticated = login(a, OLD);
        mvc.perform(get(BASE + "/students/me").session(authenticated.session()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.email").value(a.email()))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
    }
    @Test void wrongPasswordRejected() throws Exception {
        Account a = register();
        mvc.perform(json(post(BASE + "/auth/login"), a.session(), credentials(a.email(), NEW)))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"));
        mvc.perform(get(BASE + "/students/me").session(a.session().session())).andExpect(status().isUnauthorized());
    }
    @Test void preLoginCsrfTokenRejectedAfterLogin() throws Exception {
        Account a = register();
        Session authenticated = login(a, OLD);
        mvc.perform(json(patch(BASE + "/students/me"), new Session(authenticated.session(), a.session().token()),
                "{\"fullName\":\"Changed\",\"timezone\":\"Asia/Colombo\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error.code").value("CSRF_VALIDATION_FAILED"));
    }
    @Test void profileUpdateIsScopedToAuthenticatedStudent() throws Exception {
        Account a = register(), b = register();
        Session first = login(a, OLD), second = login(b, OLD);
        mvc.perform(json(patch(BASE + "/students/me"), first, "{\"fullName\":\"Updated Student\",\"timezone\":\"Asia/Colombo\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.fullName").value("Updated Student"));
        mvc.perform(get(BASE + "/students/me").session(first.session()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.fullName").value("Updated Student"));
        mvc.perform(get(BASE + "/students/me").session(second.session()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.email").value(b.email()))
                .andExpect(jsonPath("$.data.fullName").value("API Test Student"));
    }
    @Test void passwordChangeEndsSessionAndReplacesCredentials() throws Exception {
        Account a = register();
        Session authenticated = login(a, OLD);
        mvc.perform(json(put(BASE + "/students/me/password"), authenticated,
                "{\"currentPassword\":\"" + OLD + "\",\"newPassword\":\"" + NEW + "\"}"))
                .andExpect(status().isNoContent());
        assertTrue(authenticated.session().isInvalid());
        unauthorized();
        Account again = new Account(a.email(), csrf(null));
        mvc.perform(json(post(BASE + "/auth/login"), again.session(), credentials(a.email(), OLD)))
                .andExpect(status().isUnauthorized());
        login(again, NEW);
    }
    @Test void logoutInvalidatesSession() throws Exception {
        Session authenticated = login(register(), OLD);
        mvc.perform(write(post(BASE + "/auth/logout"), authenticated)).andExpect(status().isNoContent());
        assertTrue(authenticated.session().isInvalid());
        unauthorized();
    }

    private static final class FakeStudents extends StudentRepository {
        private final Map<Long, Student> profiles = new HashMap<>();
        private final Map<Long, String> hashes = new HashMap<>();
        private long nextId = 1;
        FakeStudents() { super(null); }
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
