package com.studyroute.backend.features.routegenerator.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.HashSet;
import java.util.Set;
import org.springframework.web.bind.annotation.*;
import com.studyroute.backend.features.routegenerator.service.LearningRouteService;
import static com.studyroute.backend.features.routegenerator.dto.RouteApiDtos.*;

@RestController
@RequestMapping("/api/v1/learning-routes")
public class LearningRouteController {
    private final LearningRouteService service;
    private final RouteSessionGuard guard;
    public LearningRouteController(LearningRouteService service, RouteSessionGuard guard) { this.service = service; this.guard = guard; }
    @GetMapping("/graph")
    public Object graph(HttpServletRequest request) {
        return ok("Graph retrieved successfully", service.graph(guard.requireStudent(request)));
    }
    @PostMapping("/generate")
    public Object generate(HttpServletRequest request, @Valid @RequestBody GenerateRequest body) {
        return ok("Learning route generated successfully", service.generate(guard.requireStudent(request), new HashSet<>(body.subjectIds()), body.includeCompleted()));
    }
    @GetMapping("/eligible-topics")
    public Object eligible(HttpServletRequest request, @RequestParam(name="subjectId", required=false) Long subjectId) {
        return ok("Eligible topics retrieved successfully", service.generate(guard.requireStudent(request), scope(subjectId), false).eligibleTopics());
    }
    @GetMapping("/blocked-topics")
    public Object blocked(HttpServletRequest request, @RequestParam(name="subjectId", required=false) Long subjectId) {
        return ok("Blocked topics retrieved successfully", service.generate(guard.requireStudent(request), scope(subjectId), false).blockedTopics());
    }
    @GetMapping("/validate")
    public Object validate(HttpServletRequest request) {
        return ok("Graph validation completed", service.validate(guard.requireStudent(request)));
    }
    private Set<Long> scope(Long subjectId) { return subjectId == null ? Set.of() : Set.of(subjectId); }
}
