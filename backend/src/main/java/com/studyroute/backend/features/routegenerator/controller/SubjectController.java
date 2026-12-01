package com.studyroute.backend.features.routegenerator.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.studyroute.backend.features.routegenerator.service.SubjectService;
import static com.studyroute.backend.features.routegenerator.dto.RouteApiDtos.*;

@RestController
@RequestMapping("/api/v1/subjects")
public class SubjectController {
    private final SubjectService service;
    private final RouteSessionGuard guard;
    public SubjectController(SubjectService service, RouteSessionGuard guard) { this.service = service; this.guard = guard; }
    @GetMapping
    public Object findAll(HttpServletRequest request) {
        return ok("Subjects retrieved successfully", service.findAll(guard.requireStudent(request)).stream().map(SubjectResponse::from).toList());
    }
    @GetMapping("/{subjectId}")
    public Object findOne(HttpServletRequest request, @PathVariable("subjectId") long subjectId) {
        return ok("Subject retrieved successfully", SubjectResponse.from(service.findById(guard.requireStudent(request), subjectId)));
    }
    @PostMapping
    public ResponseEntity<?> create(HttpServletRequest request, @Valid @RequestBody SubjectRequest body) {
        var s = service.create(guard.requireStudent(request), body.subjectName(), body.description());
        return ResponseEntity.created(URI.create("/api/v1/subjects/" + s.subjectId())).body(ok("Subject created successfully", SubjectResponse.from(s)));
    }
    @PutMapping("/{subjectId}")
    public Object update(HttpServletRequest request, @PathVariable("subjectId") long subjectId, @Valid @RequestBody SubjectRequest body) {
        return ok("Subject updated successfully", SubjectResponse.from(service.update(guard.requireStudent(request), subjectId, body.subjectName(), body.description())));
    }
    @DeleteMapping("/{subjectId}")
    public ResponseEntity<Void> delete(HttpServletRequest request, @PathVariable("subjectId") long subjectId) {
        service.delete(guard.requireStudent(request), subjectId);
        return ResponseEntity.noContent().build();
    }
}
