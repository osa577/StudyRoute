package com.studyroute.backend.features.routegenerator.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.studyroute.backend.features.routegenerator.service.TopicPrerequisiteService;
import static com.studyroute.backend.features.routegenerator.dto.RouteApiDtos.*;

@RestController
@RequestMapping("/api/v1")
public class TopicPrerequisiteController {
    private final TopicPrerequisiteService service;
    private final RouteSessionGuard guard;
    public TopicPrerequisiteController(TopicPrerequisiteService service, RouteSessionGuard guard) { this.service = service; this.guard = guard; }
    @GetMapping("/prerequisites")
    public Object findAll(HttpServletRequest request) {
        return ok("Prerequisites retrieved successfully", service.findAll(guard.requireStudent(request)).stream().map(EdgeResponse::from).toList());
    }
    @GetMapping("/topics/{topicId}/prerequisites")
    public Object findPrerequisites(HttpServletRequest request, @PathVariable("topicId") long topicId) {
        return ok("Prerequisites retrieved successfully", service.findPrerequisites(guard.requireStudent(request), topicId).stream().map(EdgeResponse::from).toList());
    }
    @GetMapping("/topics/{topicId}/dependents")
    public Object findDependents(HttpServletRequest request, @PathVariable("topicId") long topicId) {
        return ok("Dependents retrieved successfully", service.findDependents(guard.requireStudent(request), topicId).stream().map(EdgeResponse::from).toList());
    }
    @PostMapping("/prerequisites")
    public ResponseEntity<?> create(HttpServletRequest request, @Valid @RequestBody PrerequisiteRequest body) {
        var e = service.create(guard.requireStudent(request), body.prerequisiteTopicId(), body.dependentTopicId());
        // There is no dedicated GET endpoint for one edge in the draft contract.
        return ResponseEntity.status(201).body(ok("Prerequisite created successfully", EdgeResponse.from(e)));
    }
    @DeleteMapping("/prerequisites/{prerequisiteTopicId}/{dependentTopicId}")
    public ResponseEntity<Void> delete(HttpServletRequest request, @PathVariable("prerequisiteTopicId") long prerequisiteId, @PathVariable("dependentTopicId") long dependentId) {
        service.delete(guard.requireStudent(request), prerequisiteId, dependentId);
        return ResponseEntity.noContent().build();
    }
}
