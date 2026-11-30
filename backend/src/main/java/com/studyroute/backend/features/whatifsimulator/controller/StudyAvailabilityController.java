package com.studyroute.backend.features.whatifsimulator.controller;

import static com.studyroute.backend.features.whatifsimulator.controller.ApiResponses.*;
import static com.studyroute.backend.features.whatifsimulator.service.SimulatorAuth.studentId;

import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.AvailabilityRequest;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.AvailabilityView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.Success;
import com.studyroute.backend.features.whatifsimulator.service.StudyAvailabilityService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Study availability API (rest-api-contracts.md section 17). Identity comes only from Spring Security. */
@RestController
@RequestMapping("/api/v1/study-availability")
public class StudyAvailabilityController {
    private final StudyAvailabilityService service;

    public StudyAvailabilityController(StudyAvailabilityService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<Success<List<AvailabilityView>>> list(@AuthenticationPrincipal Long principal,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ok("Study availability retrieved", service.list(studentId(principal), from, to));
    }

    @GetMapping("/{availabilityId}")
    public ResponseEntity<Success<AvailabilityView>> get(@AuthenticationPrincipal Long principal,
            @PathVariable("availabilityId") long availabilityId) {
        return ok("Study availability retrieved", service.get(studentId(principal), availabilityId));
    }

    @PostMapping
    public ResponseEntity<Success<AvailabilityView>> create(@AuthenticationPrincipal Long principal,
            @RequestBody AvailabilityRequest body) {
        AvailabilityView view = service.create(studentId(principal), body);
        return created("/api/v1/study-availability/" + view.availabilityId(), "Study availability created", view);
    }

    @PutMapping("/{availabilityId}")
    public ResponseEntity<Success<AvailabilityView>> update(@AuthenticationPrincipal Long principal,
            @PathVariable("availabilityId") long availabilityId, @RequestBody AvailabilityRequest body) {
        return ok("Study availability updated", service.update(studentId(principal), availabilityId, body));
    }

    @DeleteMapping("/{availabilityId}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Long principal,
            @PathVariable("availabilityId") long availabilityId) {
        service.delete(studentId(principal), availabilityId);
        return noContent();
    }
}
