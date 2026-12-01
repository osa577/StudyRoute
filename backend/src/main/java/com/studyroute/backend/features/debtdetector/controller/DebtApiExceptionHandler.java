package com.studyroute.backend.features.debtdetector.controller;

import com.studyroute.backend.features.debtdetector.service.DebtServiceException;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(
        basePackages =
        "com.studyroute.backend.features.debtdetector.controller"
)
public class DebtApiExceptionHandler {

    @ExceptionHandler(DebtServiceException.class)
    public ResponseEntity<?> handleServiceException(
            DebtServiceException exception) {

        String code = switch (exception.getCode()) {
            case "TASK_NOT_FOUND" -> "RESOURCE_NOT_FOUND";
            case "TASK_DELETE_CONFLICT" -> "RESOURCE_IN_USE";
            default -> exception.getCode();
        };

        return ResponseEntity.status(exception.getStatus())
                .body(error(
                        code,
                        exception.getMessage()
                ));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<?> handleInvalidRequestBody(
            HttpMessageNotReadableException exception) {

        return ResponseEntity.badRequest()
                .body(error(
                        "VALIDATION_ERROR",
                        "Invalid or malformed request body"
                ));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<?> handleInvalidParameter(
            MethodArgumentTypeMismatchException exception) {

        return ResponseEntity.badRequest()
                .body(error(
                        "VALIDATION_ERROR",
                        "Invalid value for parameter: "
                        + exception.getName()
                ));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> handleDatabaseConflict(
            DataIntegrityViolationException exception) {

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(error(
                        "RESOURCE_IN_USE",
                        "The operation conflicts with existing academic records"
                ));
    }

    private Map<String, Object> error(
            String code,
            String message) {

        return Map.of(
                "success", false,
                "error", Map.of(
                        "code", code,
                        "message", message,
                        "details", List.of()
                ),
                "timestamp", Instant.now().toString()
        );
    }
}