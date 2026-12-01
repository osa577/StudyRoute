package com.studyroute.backend.features.routegenerator.service;

import java.util.List;

/** Feature-specific business error; controllers can map the code to the agreed HTTP contract. */
public class RouteServiceException extends RuntimeException {
    private final String code;
    private final List<Long> cycleTopicIds;

    public RouteServiceException(String code, String message) { this(code, message, List.of()); }
    public RouteServiceException(String code, String message, List<Long> cycleTopicIds) {
        super(message);
        this.code = code;
        this.cycleTopicIds = List.copyOf(cycleTopicIds);
    }
    public String getCode() { return code; }
    public List<Long> getCycleTopicIds() { return cycleTopicIds; }

    static RouteServiceException missing() { return new RouteServiceException("RESOURCE_NOT_FOUND", "Resource not found"); }
    static RouteServiceException invalid(String message) { return new RouteServiceException("VALIDATION_ERROR", message); }
    static RouteServiceException duplicate() { return new RouteServiceException("DUPLICATE_RESOURCE", "Resource already exists"); }
    static RouteServiceException inUse() { return new RouteServiceException("RESOURCE_IN_USE", "Resource has dependent records"); }
    static void requireId(long id) { if (id <= 0) throw invalid("Identifiers must be positive"); }
    static void validateText(String name, String description) {
        if (name == null || name.isBlank() || name.strip().codePointCount(0, name.strip().length()) > 150)
            throw invalid("Name must contain 1 to 150 characters");
        if (description != null && description.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 65535)
            throw invalid("Description is too long");
    }
}
