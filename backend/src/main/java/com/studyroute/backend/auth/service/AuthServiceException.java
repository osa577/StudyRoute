package com.studyroute.backend.auth.service;

public class AuthServiceException extends RuntimeException {
    private final String code;

    public AuthServiceException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
