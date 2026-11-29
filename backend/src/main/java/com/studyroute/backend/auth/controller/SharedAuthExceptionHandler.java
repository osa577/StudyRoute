package com.studyroute.backend.auth.controller;

import com.studyroute.backend.auth.service.AuthServiceException;
import java.time.Instant;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = SharedAuthController.class)
public class SharedAuthExceptionHandler {
    public record ErrorBody(String code, String message, List<?> details) {}
    public record Failure(boolean success, ErrorBody error, String timestamp) {}

    @ExceptionHandler(AuthServiceException.class)
    public ResponseEntity<Failure> service(AuthServiceException ex) {
        int status = switch (ex.getCode()) {
            case "VALIDATION_ERROR" -> 400;
            case "INVALID_CREDENTIALS", "AUTHENTICATION_REQUIRED" -> 401;
            case "DUPLICATE_RESOURCE", "CONFLICT" -> 409;
            default -> 500;
        };
        return status == 500 ? internal() : failure(status, ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Failure> malformed(HttpMessageNotReadableException ex) {
        return failure(400, "VALIDATION_ERROR", "Invalid request data");
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Failure> database(DataAccessException ex) { return internal(); }

    private static ResponseEntity<Failure> internal() {
        return failure(500, "INTERNAL_SERVER_ERROR", "Unexpected backend error");
    }
    private static ResponseEntity<Failure> failure(int status, String code, String message) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore())
            .body(new Failure(false, new ErrorBody(code, message, List.of()), Instant.now().toString()));
    }
}
