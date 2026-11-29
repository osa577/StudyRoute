package com.studyroute.backend.common.service;

/** Business error; a future controller maps the code to the shared HTTP contract. */
public class ProgressServiceException extends RuntimeException {
    private final String code;
    public ProgressServiceException(String code, String message) {
        super(message);
        this.code = code;
    }
    public String getCode() { return code; }
}
