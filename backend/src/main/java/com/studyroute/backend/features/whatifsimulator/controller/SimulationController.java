package com.studyroute.backend.features.whatifsimulator.controller;

import static com.studyroute.backend.features.whatifsimulator.controller.ApiResponses.*;
import static com.studyroute.backend.features.whatifsimulator.service.SimulatorAuth.studentId;

import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.AcceptScenarioRequest;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.AcceptedScenarioView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.ComparisonView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.CreateScenarioRequest;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.GeneratedScenarioView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.ScenarioView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.SimulatedSessionView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.Success;
import com.studyroute.backend.features.whatifsimulator.service.SimulationService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** What-If Study Route Simulator API (rest-api-contracts.md section 19). */
@RestController
@RequestMapping("/api/v1/simulations")
public class SimulationController {
    private final SimulationService service;

    public SimulationController(SimulationService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<Success<List<ScenarioView>>> list(@AuthenticationPrincipal Long principal) {
        return ok("Simulation scenarios retrieved", service.list(studentId(principal)));
    }

    @PostMapping
    public ResponseEntity<Success<ScenarioView>> create(@AuthenticationPrincipal Long principal,
            @RequestBody CreateScenarioRequest body) {
        ScenarioView view = service.create(studentId(principal), body);
        return created("/api/v1/simulations/" + view.scenarioId(), "Simulation scenario created", view);
    }

    @GetMapping("/{scenarioId}")
    public ResponseEntity<Success<ScenarioView>> get(@AuthenticationPrincipal Long principal,
            @PathVariable("scenarioId") long scenarioId) {
        return ok("Simulation scenario retrieved", service.get(studentId(principal), scenarioId));
    }

    @PostMapping("/{scenarioId}/generate")
    public ResponseEntity<Success<GeneratedScenarioView>> generate(@AuthenticationPrincipal Long principal,
            @PathVariable("scenarioId") long scenarioId) {
        return ok("Alternative schedule generated", service.generate(studentId(principal), scenarioId));
    }

    @GetMapping("/{scenarioId}/sessions")
    public ResponseEntity<Success<List<SimulatedSessionView>>> sessions(@AuthenticationPrincipal Long principal,
            @PathVariable("scenarioId") long scenarioId) {
        return ok("Simulated sessions retrieved", service.sessions(studentId(principal), scenarioId));
    }

    @GetMapping("/{scenarioId}/comparison")
    public ResponseEntity<Success<ComparisonView>> comparison(@AuthenticationPrincipal Long principal,
            @PathVariable("scenarioId") long scenarioId) {
        return ok("Schedule comparison retrieved", service.comparison(studentId(principal), scenarioId));
    }

    @PostMapping("/{scenarioId}/accept")
    public ResponseEntity<Success<AcceptedScenarioView>> accept(@AuthenticationPrincipal Long principal,
            @PathVariable("scenarioId") long scenarioId, @RequestBody AcceptScenarioRequest body) {
        AcceptedScenarioView view = service.accept(studentId(principal), scenarioId, body);
        return created("/api/v1/study-schedules/" + view.acceptedScheduleId(), "Simulated schedule accepted", view);
    }

    @PostMapping("/{scenarioId}/discard")
    public ResponseEntity<Void> discard(@AuthenticationPrincipal Long principal,
            @PathVariable("scenarioId") long scenarioId) {
        service.discard(studentId(principal), scenarioId);
        return noContent();
    }
}
