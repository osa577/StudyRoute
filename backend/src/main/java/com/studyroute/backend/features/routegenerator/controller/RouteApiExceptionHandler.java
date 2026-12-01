package com.studyroute.backend.features.routegenerator.controller;

import com.studyroute.backend.features.routegenerator.service.RouteServiceException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import static com.studyroute.backend.features.routegenerator.dto.RouteApiDtos.*;

@RestControllerAdvice(assignableTypes = {SubjectController.class, TopicController.class,
        TopicPrerequisiteController.class, LearningRouteController.class})
public class RouteApiExceptionHandler {
    @ExceptionHandler(RouteServiceException.class)
    public ResponseEntity<Failure> business(RouteServiceException ex) {
        int status = switch (ex.getCode()) {
            case "VALIDATION_ERROR" -> 400;
            case "AUTHENTICATION_REQUIRED" -> 401;
            case "ACCESS_DENIED", "CSRF_VALIDATION_FAILED" -> 403;
            case "RESOURCE_NOT_FOUND" -> 404;
            case "DUPLICATE_RESOURCE", "CIRCULAR_DEPENDENCY", "RESOURCE_IN_USE", "PREREQUISITE_NOT_SATISFIED" -> 409;
            default -> 500;
        };
        if (status == 500) return failure(500, "INTERNAL_SERVER_ERROR", "Unexpected backend error", List.of());
        List<?> details = ex.getCycleTopicIds().isEmpty() ? List.of() : List.of(Map.of("cycleTopicIds", ex.getCycleTopicIds()));
        return failure(status, ex.getCode(), ex.getMessage(), details);
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Failure> validation(MethodArgumentNotValidException ex) {
        var details = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> Map.of("field", e.getField(), "message", "Invalid or missing value")).toList();
        return failure(400, "VALIDATION_ERROR", "The request contains invalid values", details);
    }
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<Failure> malformed(Exception ex) {
        return failure(400, "VALIDATION_ERROR", "Invalid request data", List.of());
    }
    @ExceptionHandler(org.springframework.dao.DataAccessException.class)
    public ResponseEntity<Failure> database(org.springframework.dao.DataAccessException ex) {
        return failure(500, "INTERNAL_SERVER_ERROR", "Unexpected backend error", List.of());
    }
    private ResponseEntity<Failure> failure(int status, String code, String message, List<?> details) {
        return ResponseEntity.status(status).body(new Failure(false, new ErrorBody(code, message, details), Instant.now().toString()));
    }
}
