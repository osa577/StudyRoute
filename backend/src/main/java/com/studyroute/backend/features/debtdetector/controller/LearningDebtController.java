package com.studyroute.backend.features.debtdetector.controller;

import com.studyroute.backend.common.contract.TopicReader;
import com.studyroute.backend.common.contract.PrerequisiteReader;
import com.studyroute.backend.features.debtdetector.algorithm.DependencyImpactAnalyzer;
import com.studyroute.backend.features.debtdetector.dto.RecoveryApiDtos.*;
import com.studyroute.backend.features.debtdetector.service.RecoveryPlanManagementService;
import com.studyroute.backend.features.debtdetector.service.DebtServiceException;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/learning-debt")
public class LearningDebtController {

    private final RecoveryPlanManagementService service;
    private final TopicReader topicReader;
    private final PrerequisiteReader prerequisiteReader;
    private final DependencyImpactAnalyzer impactAnalyzer;

    public LearningDebtController(
            RecoveryPlanManagementService service,
            TopicReader topicReader,
            PrerequisiteReader prerequisiteReader,
            DependencyImpactAnalyzer impactAnalyzer) {

        this.service = service;
        this.topicReader = topicReader;
        this.prerequisiteReader = prerequisiteReader;
        this.impactAnalyzer = impactAnalyzer;
    }

    @GetMapping
    public Map<String, Object> getDebt(
            @AuthenticationPrincipal Long studentId) {

        long id = requireStudent(studentId);

        return success(
                "Learning debt retrieved",
                AnalysisResponse.from(
                        service.preview(id, List.of())));
    }

    @PostMapping("/analyze")
    public Map<String, Object> analyze(
            @AuthenticationPrincipal Long studentId,
            @RequestBody(required = false)
                    AnalyzeRequest request) {

        long id = requireStudent(studentId);

        return success(
                "Learning debt analyzed",
                AnalysisResponse.from(
                        service.preview(
                                id,
                                request == null
                                ? List.of()
                                : request.subjectIds())));
    }

    @GetMapping("/impact/{topicId}")
    public Map<String, Object> impact(
            @AuthenticationPrincipal Long studentId,
            @PathVariable long topicId) {

        long id = requireStudent(studentId);

        topicReader.findById(id, topicId)
                .orElseThrow(() ->
                        new DebtServiceException(
                                "RESOURCE_NOT_FOUND",
                                "Topic was not found",
                                HttpStatus.NOT_FOUND));

        List<Long> affected =
                impactAnalyzer.findAffectedTopics(
                        id,
                        topicId,
                        prerequisiteReader.findByStudentId(id));

        return success(
                "Dependency impact calculated",
                new ImpactResponse(
                        topicId,
                        affected,
                        affected.size()));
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