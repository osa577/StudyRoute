package com.studyroute.backend.auth.controller;

import com.studyroute.backend.auth.service.AuthService;
import com.studyroute.backend.auth.service.AuthServiceException;
import com.studyroute.backend.common.model.Student;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class SharedAuthController {
    private final AuthService auth;
    private final HttpSessionSecurityContextRepository contexts;
    public SharedAuthController(AuthService auth, HttpSessionSecurityContextRepository contexts) {
        this.auth = auth;
        this.contexts = contexts;
    }

    public record RegisterRequest(String fullName, String email, String password, String timezone) {}
    public record LoginRequest(String email, String password) {}
    public record ProfileRequest(String fullName, String timezone) {}
    public record PasswordRequest(String currentPassword, String newPassword) {}
    public record StudentProfile(long studentId, String fullName, String email, String timezone) {
        static StudentProfile from(Student s) {
            return new StudentProfile(s.studentId(), s.fullName(), s.email(), s.timezone());
        }
    }
    public record Success<T>(boolean success, String message, T data) {}

    @GetMapping("/auth/csrf")
    public ResponseEntity<Success<Map<String, String>>> csrf(@RequestAttribute("_csrf") CsrfToken token) {
        return ok("CSRF token retrieved", Map.of("headerName", token.getHeaderName(), "token", token.getToken()));
    }

    @PostMapping("/auth/register")
    public ResponseEntity<Success<StudentProfile>> register(@RequestBody RegisterRequest body) {
        Student s = auth.register(body.fullName(), body.email(), body.password(), body.timezone());
        return ResponseEntity.status(201).cacheControl(CacheControl.noStore())
            .body(new Success<>(true, "Student registered successfully", StudentProfile.from(s)));
    }

    @PostMapping("/auth/login")
    public ResponseEntity<Success<StudentProfile>> login(@RequestBody LoginRequest body,
            HttpServletRequest request, HttpServletResponse response) {
        Student s = auth.authenticate(body.email(), body.password());
        // Never reuse a pre-authentication session. Discard the old CSRF secret too.
        HttpSession old = request.getSession(false);
        if (old != null) old.invalidate();
        HttpSession session = request.getSession(true);
        session.setMaxInactiveInterval(30 * 60);
        // Transitional identity attribute used by the existing Route Generator on its own branch.
        session.setAttribute("studyroute.authenticatedStudentId", s.studentId());
        var authentication = UsernamePasswordAuthenticationToken.authenticated(s.studentId(), null,
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        return ok("Student authenticated successfully", StudentProfile.from(s));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        endSession(request, response);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    @GetMapping("/students/me")
    public ResponseEntity<Success<StudentProfile>> profile(@AuthenticationPrincipal Long studentId) {
        return ok("Student profile retrieved", StudentProfile.from(auth.getProfile(requireId(studentId))));
    }

    @PatchMapping("/students/me")
    public ResponseEntity<Success<StudentProfile>> update(@AuthenticationPrincipal Long studentId,
            @RequestBody ProfileRequest body) {
        return ok("Student profile updated", StudentProfile.from(
            auth.updateProfile(requireId(studentId), body.fullName(), body.timezone())));
    }

    @PutMapping("/students/me/password")
    public ResponseEntity<Void> password(@AuthenticationPrincipal Long studentId,
            @RequestBody PasswordRequest body, HttpServletRequest request, HttpServletResponse response) {
        auth.changePassword(requireId(studentId), body.currentPassword(), body.newPassword());
        endSession(request, response);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    private void endSession(HttpServletRequest request, HttpServletResponse response) {
        var handler = new SecurityContextLogoutHandler();
        handler.setSecurityContextRepository(contexts);
        handler.logout(request, response, SecurityContextHolder.getContext().getAuthentication());
    }

    private static long requireId(Long id) {
        if (id == null || id <= 0) throw new AuthServiceException("AUTHENTICATION_REQUIRED", "Authentication required");
        return id;
    }

    private static <T> ResponseEntity<Success<T>> ok(String message, T data) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Success<>(true, message, data));
    }
}
