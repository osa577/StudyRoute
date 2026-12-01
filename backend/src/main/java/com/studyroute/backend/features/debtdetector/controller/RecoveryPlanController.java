package com.studyroute.backend.features.debtdetector.controller;

import com.studyroute.backend.features.debtdetector.dto.RecoveryApiDtos.*;
import com.studyroute.backend.features.debtdetector.model.RecoveryPlanDetails;
import com.studyroute.backend.features.debtdetector.model.RecoveryItem;
import com.studyroute.backend.features.debtdetector.service.RecoveryPlanManagementService;
import com.studyroute.backend.features.debtdetector.service.DebtServiceException;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class RecoveryPlanController {

    private final RecoveryPlanManagementService service;

    public RecoveryPlanController(
            RecoveryPlanManagementService service) {

        this.service = service;
    }

    @PostMapping("/recovery-plans/generate")
    public ResponseEntity<Map<String, Object>> generate(
            @AuthenticationPrincipal Long studentId,
            @RequestBody GenerateRequest request) {

        long id = requireStudent(studentId);

        RecoveryPlanDetails details =
                service.generateAndSave(
                        id,
                        request.planTitle(),
                        request.subjectIds());

        return created(
                id, details, "Recovery plan generated");
    }

    @GetMapping("/recovery-plans")
    public Map<String, Object> list(
            @AuthenticationPrincipal Long studentId) {

        long id = requireStudent(studentId);

        return success(
                "Recovery plans retrieved",
                service.getPlans(id).stream()
                        .map(PlanSummary::from)
                        .toList());
    }

    @GetMapping("/recovery-plans/{planId}")
    public Map<String, Object> getPlan(
            @AuthenticationPrincipal Long studentId,
            @PathVariable long planId) {

        long id = requireStudent(studentId);

        return success(
                "Recovery plan retrieved",
                toResponse(
                        id, service.getPlan(id, planId)));
    }

    @PostMapping("/recovery-plans/{planId}/recalculate")
    public ResponseEntity<Map<String, Object>> recalculate(
            @AuthenticationPrincipal Long studentId,
            @PathVariable long planId,
            @RequestBody(required = false)
                    GenerateRequest request) {

        long id = requireStudent(studentId);

        RecoveryPlanDetails details =
                service.recalculate(
                        id,
                        planId,
                        request == null
                        ? null : request.planTitle(),
                        request == null
                        ? List.of() : request.subjectIds());

        return created(
                id, details, "Revised recovery plan generated");
    }

    @PatchMapping("/recovery-plans/{planId}/status")
    public Map<String, Object> updatePlanStatus(
            @AuthenticationPrincipal Long studentId,
            @PathVariable long planId,
            @RequestBody PlanStatusRequest request) {

        long id = requireStudent(studentId);

        return success(
                "Recovery plan status updated",
                toResponse(
                        id,
                        service.updatePlanStatus(
                                id,
                                planId,
                                request.planStatus())));
    }

    @PatchMapping("/recovery-items/{itemId}/status")
    public Map<String, Object> updateItemStatus(
            @AuthenticationPrincipal Long studentId,
            @PathVariable long itemId,
            @RequestBody ItemStatusRequest request) {

        long id = requireStudent(studentId);

        RecoveryItem item =
                service.updateItemStatus(
                        id,
                        itemId,
                        request.recoveryStatus());

        return success(
                "Recovery item status updated",
                itemResponse(id, item));
    }

    private ItemResponse itemResponse(
            long studentId, RecoveryItem item) {

        return ItemResponse.from(
                item,
                service.missingPrerequisites(
                        studentId, item.topicId()));
    }

    private PlanResponse toResponse(
            long studentId,
            RecoveryPlanDetails details) {

        var plan = details.plan();

        return new PlanResponse(
                plan.recoveryPlanId(),
                plan.planTitle(),
                plan.planStatus(),
                plan.generatedAt(),
                plan.updatedAt(),
                details.totalEstimatedMinutes(),
                details.completedCount(),
                details.items().stream()
                        .map(item ->
                                itemResponse(studentId, item))
                        .toList()
        );
    }

    private ResponseEntity<Map<String, Object>> created(
            long studentId,
            RecoveryPlanDetails details,
            String message) {

        return ResponseEntity.created(
                URI.create(
                        "/api/v1/recovery-plans/"
                        + details.plan().recoveryPlanId()))
                .body(success(
                        message,
                        toResponse(studentId, details)));
    }

    private long requireStudent(Long studentId) {

        if (studentId == null || studentId <= 0) {

            throw new DebtServiceException(
                    "AUTHENTICATION_REQUIRED",
                    "Authentication required",
                    HttpStatus.UNAUTHORIZED);
        }

        return studentId;
    }

    private Map<String, Object> success(
            String message, Object data) {

        return Map.of(
                "success", true,
                "message", message,
                "data", data);
    }
}