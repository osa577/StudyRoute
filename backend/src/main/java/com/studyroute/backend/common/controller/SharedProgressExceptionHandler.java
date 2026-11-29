package com.studyroute.backend.common.controller;

import com.studyroute.backend.common.service.ProgressServiceException;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Scoped to progress controllers; leaves existing authentication and route handlers intact. */
@RestControllerAdvice(assignableTypes = {SharedProgressController.class, DashboardController.class})
public class SharedProgressExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(SharedProgressExceptionHandler.class);
    public record ErrorBody(String code, String message, List<?> details) {}
    public record Failure(boolean success, ErrorBody error, String timestamp) {}

    @ExceptionHandler(ProgressServiceException.class)
    public ResponseEntity<Failure> service(ProgressServiceException ex) {
        int status = switch (ex.getCode()) {
            case "VALIDATION_ERROR" -> 400;
            case "AUTHENTICATION_REQUIRED" -> 401;
            case "RESOURCE_NOT_FOUND" -> 404;
            case "CONFLICT", "DUPLICATE_RESOURCE" -> 409;
            default -> 500;
        };
        return status == 500 ? internal(ex) : failure(status, ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Failure> malformed(Exception ex) {
        return failure(400, "VALIDATION_ERROR", "Invalid request data");
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class, IllegalStateException.class})
    public ResponseEntity<Failure> backend(RuntimeException ex) {
        return internal(ex);
    }

    private static ResponseEntity<Failure> internal(RuntimeException ex) {
        LOG.error("Shared progress operation failed ({})", ex.getClass().getSimpleName());
        return failure(500, "INTERNAL_SERVER_ERROR", "Unexpected backend error");
    }

    private static ResponseEntity<Failure> failure(int status, String code, String message) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore())
                .body(new Failure(false, new ErrorBody(code, message, List.of()), Instant.now().toString()));
    }
}
