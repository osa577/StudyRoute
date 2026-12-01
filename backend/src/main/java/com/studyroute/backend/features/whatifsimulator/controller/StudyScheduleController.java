package com.studyroute.backend.features.whatifsimulator.controller;

import static com.studyroute.backend.features.whatifsimulator.controller.ApiResponses.*;
import static com.studyroute.backend.features.whatifsimulator.service.SimulatorAuth.studentId;

import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.GenerateScheduleRequest;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.GeneratedScheduleView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.ScheduleStatusRequest;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.ScheduleView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.SessionView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.Success;
import com.studyroute.backend.features.whatifsimulator.service.StudyScheduleService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Study schedule API (rest-api-contracts.md section 18). */
@RestController
@RequestMapping("/api/v1/study-schedules")
public class StudyScheduleController {
    private final StudyScheduleService service;

    public StudyScheduleController(StudyScheduleService service) {
        this.service = service;
    }

    @PostMapping("/generate")
    public ResponseEntity<Success<GeneratedScheduleView>> generate(@AuthenticationPrincipal Long principal,
            @RequestBody GenerateScheduleRequest body) {
        GeneratedScheduleView view = service.generate(studentId(principal), body);
        return created("/api/v1/study-schedules/" + view.scheduleId(), "Draft study schedule generated", view);
    }

    @GetMapping
    public ResponseEntity<Success<List<ScheduleView>>> list(@AuthenticationPrincipal Long principal) {
        return ok("Study schedules retrieved", service.list(studentId(principal)));
    }

    /** Returns data null (not 404) when the student has no active schedule yet. */
    @GetMapping("/active")
    public ResponseEntity<Success<ScheduleView>> active(@AuthenticationPrincipal Long principal) {
        var active = service.active(studentId(principal));
        return ok(active.isPresent() ? "Active study schedule retrieved" : "No active study schedule", active.orElse(null));
    }

    @GetMapping("/{scheduleId}")
    public ResponseEntity<Success<ScheduleView>> get(@AuthenticationPrincipal Long principal,
            @PathVariable("scheduleId") long scheduleId) {
        return ok("Study schedule retrieved", service.get(studentId(principal), scheduleId));
    }

    @GetMapping("/{scheduleId}/sessions")
    public ResponseEntity<Success<List<SessionView>>> sessions(@AuthenticationPrincipal Long principal,
            @PathVariable("scheduleId") long scheduleId) {
        return ok("Study sessions retrieved", service.sessions(studentId(principal), scheduleId));
    }

    @PatchMapping("/{scheduleId}/status")
    public ResponseEntity<Success<ScheduleView>> status(@AuthenticationPrincipal Long principal,
            @PathVariable("scheduleId") long scheduleId, @RequestBody ScheduleStatusRequest body) {
        return ok("Study schedule status updated", service.updateStatus(studentId(principal), scheduleId, body));
    }
}
