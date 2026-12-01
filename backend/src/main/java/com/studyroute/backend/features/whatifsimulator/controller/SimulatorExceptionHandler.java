package com.studyroute.backend.features.whatifsimulator.controller;

import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.FieldError;
import com.studyroute.backend.features.whatifsimulator.service.SimulatorException;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Maps simulator errors to the shared error contract. Scoped to this feature's controllers only.
 * Internal exception messages, SQL and stack traces are never returned.
 */
@RestControllerAdvice(assignableTypes = {StudyAvailabilityController.class, StudyScheduleController.class,
        StudySessionController.class, SimulationController.class})
public class SimulatorExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(SimulatorExceptionHandler.class);

    public record ErrorBody(String code, String message, List<FieldError> details) {}
    public record Failure(boolean success, ErrorBody error, String timestamp) {}

    @ExceptionHandler(SimulatorException.class)
    public ResponseEntity<Failure> business(SimulatorException ex) {
        int status = switch (ex.getCode()) {
            case "VALIDATION_ERROR" -> 400;
            case "AUTHENTICATION_REQUIRED" -> 401;
            case "ACCESS_DENIED" -> 403;
            case "RESOURCE_NOT_FOUND" -> 404;
            case "AVAILABILITY_CONFLICT", "SCHEDULE_CONFLICT", "STALE_SIMULATION", "INVALID_STATE_TRANSITION",
                 "DUPLICATE_RESOURCE" -> 409;
            default -> 500;
        };
        if (status == 500) return internal(ex);
        return failure(status, ex.getCode(), ex.getMessage(), ex.getDetails());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Failure> malformed(Exception ex) {
        return failure(400, "VALIDATION_ERROR", "Invalid request data", List.of());
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<Failure> duplicate(DuplicateKeyException ex) {
        return failure(409, "DUPLICATE_RESOURCE", "The resource already exists", List.of());
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class, IllegalStateException.class,
            IllegalArgumentException.class})
    public ResponseEntity<Failure> backend(RuntimeException ex) {
        return internal(ex);
    }

    private static ResponseEntity<Failure> internal(RuntimeException ex) {
        LOG.error("Simulator operation failed ({})", ex.getClass().getSimpleName());
        return failure(500, "INTERNAL_SERVER_ERROR", "Unexpected backend error", List.of());
    }

    private static ResponseEntity<Failure> failure(int status, String code, String message, List<FieldError> details) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore())
                .body(new Failure(false, new ErrorBody(code, message, details), Instant.now().toString()));
    }
}
