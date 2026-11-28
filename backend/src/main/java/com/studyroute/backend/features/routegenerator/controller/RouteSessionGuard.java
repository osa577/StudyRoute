package com.studyroute.backend.features.routegenerator.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.stereotype.Component;
import com.studyroute.backend.features.routegenerator.service.RouteServiceException;

/** Provisional adapter: only trusted server-side authentication may set these attributes.
 * No development bypass, request student ID or public session-setting endpoint is provided.
 * Replace/adapt to the team's approved authentication and CSRF mechanism before integration.
 */
@Component
public class RouteSessionGuard {
    public static final String STUDENT_ATTRIBUTE = "studyroute.authenticatedStudentId";
    public static final String CSRF_ATTRIBUTE = "studyroute.csrfToken";
    public static final String CSRF_HEADER = "X-CSRF-TOKEN";

    public long requireStudent(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute(STUDENT_ATTRIBUTE) instanceof Long id) || id <= 0) {
            throw new RouteServiceException("AUTHENTICATION_REQUIRED", "Authentication required");
        }
        if (!"GET".equals(request.getMethod()) && !"HEAD".equals(request.getMethod())) {
            Object expected = session.getAttribute(CSRF_ATTRIBUTE);
            String supplied = request.getHeader(CSRF_HEADER);
            if (!(expected instanceof String token) || token.isBlank() || supplied == null ||
                !MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8))) {
                throw new RouteServiceException("CSRF_VALIDATION_FAILED", "Invalid CSRF token");
            }
        }
        return id;
    }
}
