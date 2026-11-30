package com.studyroute.backend.features.whatifsimulator.service;

import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.FieldError;
import java.util.List;

/**
 * Business error with a shared API error code (rest-api-contracts.md section 8). Unchecked, so any
 * surrounding transaction is rolled back. Messages are fixed, user-safe strings.
 */
public class SimulatorException extends RuntimeException {
    private final String code;
    private final List<FieldError> details;

    public SimulatorException(String code, String message) {
        this(code, message, List.of());
    }

    public SimulatorException(String code, String message, List<FieldError> details) {
        super(message);
        this.code = code;
        this.details = List.copyOf(details);
    }

    public String getCode() { return code; }
    public List<FieldError> getDetails() { return details; }

    public static SimulatorException invalid(String field, String message) {
        return new SimulatorException("VALIDATION_ERROR", "The request contains invalid values",
                List.of(new FieldError(field, message)));
    }

    public static SimulatorException notFound() {
        return new SimulatorException("RESOURCE_NOT_FOUND", "Resource not found");
    }

    public static SimulatorException stale(String message) {
        return new SimulatorException("STALE_SIMULATION", message);
    }

    public static SimulatorException transition(String message) {
        return new SimulatorException("INVALID_STATE_TRANSITION", message);
    }
}
