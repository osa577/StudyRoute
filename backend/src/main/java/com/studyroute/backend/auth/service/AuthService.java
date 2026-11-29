package com.studyroute.backend.auth.service;

import com.studyroute.backend.auth.repository.StudentRepository;
import com.studyroute.backend.common.model.Student;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Email;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final int MIN_PASSWORD_CODE_POINTS = 12;
    private static final int MAX_BCRYPT_BYTES = 72;
    private final StudentRepository students;
    private final PasswordEncoder passwords;
    private final Validator validator;
    private final String dummyHash;

    public AuthService(StudentRepository students, PasswordEncoder passwords, Validator validator) {
        this.students = students;
        this.passwords = passwords;
        this.validator = validator;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public Student register(String fullName, String email, String password, String timezone) {
        String name = validName(fullName);
        String normalizedEmail = validEmail(email);
        String zone = validTimezone(timezone);
        validateNewPassword(password);
        String hash = passwords.encode(password);
        try {
            long id = students.create(name, normalizedEmail, hash, zone, Instant.now());
            return requireStudent(id);
        } catch (DuplicateKeyException ex) {
            throw new AuthServiceException("DUPLICATE_RESOURCE",
                    "Registration could not be completed with the supplied details");
        }
    }

    // This method verifies credentials only. The security/controller layer establishes the session.
    @Transactional(readOnly = true)
    public Student authenticate(String email, String password) {
        String normalizedEmail = normalizeEmail(email);
        if (!emailValid(normalizedEmail) || !passwordUsable(password)) {
            throw invalidCredentials();
        }
        Optional<Student> candidate = students.findByEmail(normalizedEmail);
        Optional<String> stored = candidate.flatMap(s -> students.findPasswordHashById(s.studentId()));
        // Perform a BCrypt check even if the account does not exist or has an unsupported hash.
        boolean supported = stored.filter(AuthService::isBcryptHash).isPresent();
        boolean matches = passwords.matches(password, supported ? stored.orElseThrow() : dummyHash);
        if (!matches || !supported || candidate.isEmpty()) {
            throw invalidCredentials();
        }
        return candidate.orElseThrow();
    }

    @Transactional(readOnly = true)
    public Student getProfile(long authenticatedStudentId) {
        return requireStudent(authenticatedStudentId);
    }

    // A null field means unchanged. Email is not editable in this stage.
    @Transactional
    public Student updateProfile(long authenticatedStudentId, String fullName, String timezone) {
        Student current = requireStudent(authenticatedStudentId);
        String name = fullName == null ? current.fullName() : validName(fullName);
        String zone = timezone == null ? current.timezone() : validTimezone(timezone);
        students.updateProfile(authenticatedStudentId, name, zone, Instant.now());
        return requireStudent(authenticatedStudentId);
    }

    @Transactional
    public void changePassword(long authenticatedStudentId, String currentPassword, String newPassword) {
        requireStudent(authenticatedStudentId);
        validateNewPassword(newPassword);
        String oldHash = students.findPasswordHashById(authenticatedStudentId)
                .filter(AuthService::isBcryptHash).orElseThrow(AuthService::invalidCredentials);
        if (!passwordUsable(currentPassword) || !passwords.matches(currentPassword, oldHash)) {
            throw invalidCredentials();
        }
        String newHash = passwords.encode(newPassword);
        if (students.updatePasswordHash(authenticatedStudentId, oldHash, newHash, Instant.now()) != 1) {
            throw new AuthServiceException("CONFLICT", "Credentials changed concurrently; please sign in again");
        }
    }

    private Student requireStudent(long id) {
        if (id <= 0) {
            throw new AuthServiceException("AUTHENTICATION_REQUIRED", "Authentication required");
        }
        return students.findById(id).orElseThrow(() ->
                new AuthServiceException("AUTHENTICATION_REQUIRED", "Authentication required"));
    }

    private static String validName(String value) {
        if (value == null || value.isBlank() || value.strip().length() > 150) {
            throw validation("Full name is required and must not exceed 150 characters");
        }
        return value.strip();
    }

    private static String normalizeEmail(String value) {
        return value == null ? null : value.strip().toLowerCase(Locale.ROOT);
    }

    private boolean emailValid(String value) {
        return value != null && !value.isBlank() && value.length() <= 254
                && validator.validate(new EmailInput(value)).isEmpty();
    }

    private String validEmail(String value) {
        String normalized = normalizeEmail(value);
        if (!emailValid(normalized)) {
            throw validation("A valid email address is required");
        }
        return normalized;
    }

    private record EmailInput(@Email String email) {}

    private static String validTimezone(String value) {
        if (value == null || value.isBlank() || value.length() > 100
                || !ZoneId.getAvailableZoneIds().contains(value)) {
            throw validation("A supported IANA timezone is required");
        }
        return value;
    }

    private static boolean passwordUsable(String value) {
        return value != null && !value.isEmpty() && value.length() <= MAX_BCRYPT_BYTES
                && value.indexOf('\0') < 0 && StandardCharsets.UTF_8.newEncoder().canEncode(value)
                && value.getBytes(StandardCharsets.UTF_8).length <= MAX_BCRYPT_BYTES;
    }

    private static void validateNewPassword(String value) {
        if (!passwordUsable(value) || value.codePointCount(0, value.length()) < MIN_PASSWORD_CODE_POINTS
                || value.isBlank()) {
            throw validation("Password must contain at least 12 characters and at most 72 UTF-8 bytes");
        }
    }

    private static boolean isBcryptHash(String value) {
        return value != null && value.matches("\\$2[aby]\\$(?:0[4-9]|[12][0-9]|3[01])\\$[./A-Za-z0-9]{53}");
    }

    private static AuthServiceException validation(String message) {
        return new AuthServiceException("VALIDATION_ERROR", message);
    }

    private static AuthServiceException invalidCredentials() {
        return new AuthServiceException("INVALID_CREDENTIALS", "Invalid credentials");
    }
}
