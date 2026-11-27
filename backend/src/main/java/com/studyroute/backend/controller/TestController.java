package com.studyroute.backend.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class TestController {

    private final JdbcTemplate jdbcTemplate;

    public TestController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Test Spring Boot server
    @GetMapping("/api/test")
    public Map<String, String> testServer() {
        return Map.of(
            "application", "StudyRoute",
            "status", "success",
            "message", "Spring Boot backend is working"
        );
    }

    // Test database connectivity
    @GetMapping("/api/test/database")
    public Map<String, String> testDatabase() {
        jdbcTemplate.queryForObject("SELECT 1", Integer.class);

        return Map.of(
            "status", "success",
            "database", "Connected",
            "message", "Database connection successful"
        );
    }
}
