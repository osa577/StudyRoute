package com.studyroute.backend.features.routegenerator.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.studyroute.backend.common.model.Topic;
import com.studyroute.backend.features.routegenerator.service.TopicService;
import com.studyroute.backend.features.routegenerator.repository.TopicProgressReadRepository;
import com.studyroute.backend.features.routegenerator.repository.TopicProgressReadRepository.Progress;
import static com.studyroute.backend.features.routegenerator.dto.RouteApiDtos.*;

@RestController
@RequestMapping("/api/v1")
public class TopicController {
    private final TopicService service;
    private final TopicProgressReadRepository progress;
    private final RouteSessionGuard guard;
    public TopicController(TopicService service, TopicProgressReadRepository progress, RouteSessionGuard guard) {
        this.service = service; this.progress = progress; this.guard = guard;
    }
    private TopicResponse response(Topic t, Map<Long, Progress> data) {
        Progress p = data.getOrDefault(t.topicId(), new Progress("NOT_STARTED", null));
        return new TopicResponse(t.topicId(), t.subjectId(), t.topicName(), t.description(), t.estimatedMinutes(), p.completionStatus(), p.confidenceLevel());
    }
    private List<TopicResponse> responses(long student, List<Topic> topics) {
        var data = progress.findAll(student);
        return topics.stream().map(t -> response(t, data)).toList();
    }
    @GetMapping("/topics")
    public Object findAll(HttpServletRequest request) {
        long id = guard.requireStudent(request);
        return ok("Topics retrieved successfully", responses(id, service.findAll(id)));
    }
    @GetMapping("/subjects/{subjectId}/topics")
    public Object findBySubject(HttpServletRequest request, @PathVariable("subjectId") long subjectId) {
        long id = guard.requireStudent(request);
        return ok("Topics retrieved successfully", responses(id, service.findBySubject(id, subjectId)));
    }
    @GetMapping("/topics/{topicId}")
    public Object findOne(HttpServletRequest request, @PathVariable("topicId") long topicId) {
        long id = guard.requireStudent(request);
        return ok("Topic retrieved successfully", response(service.findById(id, topicId), progress.findAll(id)));
    }
    @PostMapping("/subjects/{subjectId}/topics")
    public ResponseEntity<?> create(HttpServletRequest request, @PathVariable("subjectId") long subjectId, @Valid @RequestBody TopicRequest body) {
        long id = guard.requireStudent(request);
        var t = service.create(id, subjectId, body.topicName(), body.description(), body.estimatedMinutes());
        return ResponseEntity.created(URI.create("/api/v1/topics/" + t.topicId())).body(ok("Topic created successfully", response(t, progress.findAll(id))));
    }
    @PutMapping("/topics/{topicId}")
    public Object update(HttpServletRequest request, @PathVariable("topicId") long topicId, @Valid @RequestBody TopicRequest body) {
        long id = guard.requireStudent(request);
        return ok("Topic updated successfully", response(service.update(id, topicId, body.topicName(), body.description(), body.estimatedMinutes()), progress.findAll(id)));
    }
    @DeleteMapping("/topics/{topicId}")
    public ResponseEntity<Void> delete(HttpServletRequest request, @PathVariable("topicId") long topicId) {
        service.delete(guard.requireStudent(request), topicId);
        return ResponseEntity.noContent().build();
    }
}
