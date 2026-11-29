package com.studyroute.backend.features.routegenerator.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import com.studyroute.backend.features.routegenerator.service.RouteServiceException;

/** Identity comes from the shared Spring Security context. The shared filter chain
 * authenticates API requests and validates CSRF on unsafe HTTP methods.
 * No separate legacy session token, client-supplied identity or bypass is accepted.
 */
@Component
public class RouteSessionGuard {
    public long requireStudent(HttpServletRequest request) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Long studentId) || studentId <= 0) {
            throw new RouteServiceException("AUTHENTICATION_REQUIRED", "Authentication required");
        }
        return studentId;
    }
}
