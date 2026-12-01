package com.studyroute.backend.features.whatifsimulator.controller;

import static com.studyroute.backend.features.whatifsimulator.controller.ApiResponses.*;
import static com.studyroute.backend.features.whatifsimulator.service.SimulatorAuth.studentId;

import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.SessionStatusRequest;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.SessionUpdateView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.SessionView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.Success;
import com.studyroute.backend.features.whatifsimulator.service.StudyScheduleService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Study session API (rest-api-contracts.md section 18.4). */
@RestController
@RequestMapping("/api/v1/study-sessions")
public class StudySessionController {
    private final StudyScheduleService service;

    public StudySessionController(StudyScheduleService service) {
        this.service = service;
    }

    @GetMapping("/{sessionId}")
    public ResponseEntity<Success<SessionView>> get(@AuthenticationPrincipal Long principal,
            @PathVariable("sessionId") long sessionId) {
        return ok("Study session retrieved", service.session(studentId(principal), sessionId));
    }

    @PatchMapping("/{sessionId}/status")
    public ResponseEntity<Success<SessionUpdateView>> status(@AuthenticationPrincipal Long principal,
            @PathVariable("sessionId") long sessionId, @RequestBody SessionStatusRequest body) {
        return ok("Study session status updated", service.updateSessionStatus(studentId(principal), sessionId, body));
    }
}
