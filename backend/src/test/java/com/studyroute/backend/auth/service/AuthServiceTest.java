package com.studyroute.backend.auth.service;

import com.studyroute.backend.auth.config.PasswordEncodingConfig;
import com.studyroute.backend.auth.repository.StudentRepository;
import com.studyroute.backend.common.model.Student;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;

/** Service-level tests: no Spring server or database connection is started. */
class AuthServiceTest {
    private static final String EMAIL = "auth-unit@example.invalid";
    private static final String OLD = "UnitTestPassword@2026";
    private static final String NEW = "UnitTestChanged@2026";
    private static final String ZONE = "Asia/Colombo";
    private static ValidatorFactory factory;
    private FakeStudents students;
    private BCryptPasswordEncoder encoder;
    private AuthService auth;

    @BeforeAll static void startValidator() { factory = Validation.buildDefaultValidatorFactory(); }
    @AfterAll static void closeValidator() { if (factory != null) factory.close(); }
    @BeforeEach void setup() {
        students = new FakeStudents();
        // Use a lower cost for fast tests; production cost is checked separately.
        encoder = new BCryptPasswordEncoder(4);
        auth = new AuthService(students, encoder, factory.getValidator());
    }

    private Student register() { return auth.register("Test Student", EMAIL, OLD, ZONE); }
    private static void error(String code, org.junit.jupiter.api.function.Executable operation) {
        assertEquals(code, assertThrows(AuthServiceException.class, operation).getCode());
    }

    @Test void registrationNormalizesAndHashesPassword() {
        Student s = auth.register("  Test Student  ", "  AUTH-UNIT@EXAMPLE.INVALID  ", OLD, ZONE);
        assertEquals("Test Student", s.fullName());
        assertEquals(EMAIL, s.email());
        assertEquals(ZONE, s.timezone());
        String stored = students.findPasswordHashById(s.studentId()).orElseThrow();
        assertNotEquals(OLD, stored);
        assertTrue(encoder.matches(OLD, stored));
    }
    @Test void productionEncoderUsesCost12() {
        var production = new PasswordEncodingConfig().passwordEncoder();
        String hash = production.encode(OLD);
        assertTrue(hash.matches("\\$2[aby]\\$12\\$[./A-Za-z0-9]{53}"));
        assertTrue(production.matches(OLD, hash));
    }
    @Test void duplicateEmailRejectedAfterNormalization() {
        register();
        error("DUPLICATE_RESOURCE", () -> auth.register("Other", "AUTH-UNIT@EXAMPLE.INVALID", OLD, ZONE));
        assertEquals(1, students.profiles.size());
    }
    @Test void invalidNameRejected() {
        error("VALIDATION_ERROR", () -> auth.register("   ", EMAIL, OLD, ZONE));
        assertTrue(students.profiles.isEmpty());
    }
    @Test void invalidEmailRejected() {
        error("VALIDATION_ERROR", () -> auth.register("Test", "not-an-email", OLD, ZONE));
        assertTrue(students.profiles.isEmpty());
    }
    @Test void invalidTimezoneRejected() {
        error("VALIDATION_ERROR", () -> auth.register("Test", EMAIL, OLD, "Invalid/Zone"));
        assertTrue(students.profiles.isEmpty());
    }
    @Test void shortPasswordRejected() {
        error("VALIDATION_ERROR", () -> auth.register("Test", EMAIL, "too-short", ZONE));
        assertTrue(students.profiles.isEmpty());
    }
    @Test void bcryptUtf8ByteLimitEnforced() {
        error("VALIDATION_ERROR", () -> auth.register("Test", EMAIL, "é".repeat(37), ZONE));
        assertTrue(students.profiles.isEmpty());
        Student s = auth.register("Test", EMAIL, "é".repeat(36), ZONE);
        assertEquals(s.studentId(), auth.authenticate(EMAIL, "é".repeat(36)).studentId());
    }
    @Test void validCredentialsAuthenticate() {
        Student s = register();
        assertEquals(s.studentId(), auth.authenticate("AUTH-UNIT@EXAMPLE.INVALID", OLD).studentId());
    }
    @Test void wrongPasswordAndUnknownEmailReturnSameError() {
        register();
        var wrong = assertThrows(AuthServiceException.class, () -> auth.authenticate(EMAIL, NEW));
        var absent = assertThrows(AuthServiceException.class, () -> auth.authenticate("missing@example.invalid", OLD));
        assertEquals("INVALID_CREDENTIALS", wrong.getCode());
        assertEquals(wrong.getCode(), absent.getCode());
        assertEquals(wrong.getMessage(), absent.getMessage());
    }
    @Test void profileUpdatePreservesUnchangedFieldsAndOtherStudent() {
        Student s = register();
        Student other = auth.register("Other Student", "other@example.invalid", OLD, ZONE);
        Student updated = auth.updateProfile(s.studentId(), "Updated", null);
        assertEquals("Updated", updated.fullName());
        assertEquals(EMAIL, updated.email());
        assertEquals(ZONE, updated.timezone());
        assertEquals(other, auth.getProfile(other.studentId()));
    }
    @Test void unknownStudentProfileRejected() {
        error("AUTHENTICATION_REQUIRED", () -> auth.getProfile(999));
    }
    @Test void passwordChangeRejectsOldPasswordAndAcceptsNewPassword() {
        Student s = register();
        auth.changePassword(s.studentId(), OLD, NEW);
        error("INVALID_CREDENTIALS", () -> auth.authenticate(EMAIL, OLD));
        assertEquals(s.studentId(), auth.authenticate(EMAIL, NEW).studentId());
    }
    @Test void wrongCurrentPasswordDoesNotChangeStoredHash() {
        Student s = register();
        String before = students.findPasswordHashById(s.studentId()).orElseThrow();
        error("INVALID_CREDENTIALS", () -> auth.changePassword(s.studentId(), NEW, NEW));
        assertEquals(before, students.findPasswordHashById(s.studentId()).orElseThrow());
    }
    @Test void concurrentPasswordUpdateConflictHandled() {
        Student s = register();
        students.rejectPasswordUpdate = true;
        error("CONFLICT", () -> auth.changePassword(s.studentId(), OLD, NEW));
        assertEquals(s.studentId(), auth.authenticate(EMAIL, OLD).studentId());
    }

    /** Substitute for the JDBC repository. Its behavior is not evidence of SQL enforcement. */
    private static final class FakeStudents extends StudentRepository {
        private final Map<Long, Student> profiles = new HashMap<>();
        private final Map<Long, String> hashes = new HashMap<>();
        private long nextId = 1;
        private boolean rejectPasswordUpdate;
        FakeStudents() { super(null); }
        @Override public Optional<Student> findById(long id) { return Optional.ofNullable(profiles.get(id)); }
        @Override public Optional<Student> findByEmail(String email) {
            return profiles.values().stream().filter(s -> s.email().equals(email)).findFirst();
        }
        @Override public Optional<String> findPasswordHashById(long id) { return Optional.ofNullable(hashes.get(id)); }
        @Override public long create(String name, String email, String hash, String zone, Instant now) {
            if (findByEmail(email).isPresent()) throw new DuplicateKeyException("Synthetic duplicate");
            long id = nextId++;
            profiles.put(id, new Student(id, name, email, zone, now, now));
            hashes.put(id, hash);
            return id;
        }
        @Override public int updateProfile(long id, String name, String zone, Instant now) {
            Student s = profiles.get(id);
            if (s == null) return 0;
            profiles.put(id, new Student(id, name, s.email(), zone, s.createdAt(), now));
            return 1;
        }
        @Override public int updatePasswordHash(long id, String expected, String replacement, Instant now) {
            if (rejectPasswordUpdate || !expected.equals(hashes.get(id))) return 0;
            hashes.put(id, replacement);
            Student s = profiles.get(id);
            profiles.put(id, new Student(id, s.fullName(), s.email(), s.timezone(), s.createdAt(), now));
            return 1;
        }
    }
}
