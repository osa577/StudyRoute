package com.studyroute.backend.features.debtdetector.service;

import com.studyroute.backend.common.contract.TopicReader;
import com.studyroute.backend.common.contract.SubjectReader;
import com.studyroute.backend.common.contract.PrerequisiteReader;
import com.studyroute.backend.common.contract.ProgressReader;
import com.studyroute.backend.common.model.Topic;
import com.studyroute.backend.common.model.TopicPrerequisite;

import com.studyroute.backend.features.debtdetector.algorithm.PrerequisiteEligibilityAnalyzer;
import com.studyroute.backend.features.debtdetector.model.*;
import com.studyroute.backend.features.debtdetector.repository.RecoveryPlanRepository;
import com.studyroute.backend.features.debtdetector.repository.RecoveryItemRepository;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayDeque;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RecoveryPlanManagementService {

    private final RecoveryPlanRepository planRepository;
    private final RecoveryItemRepository itemRepository;
    private final RecoveryPlanService generationService;
    private final SubjectReader subjectReader;
    private final TopicReader topicReader;
    private final PrerequisiteReader prerequisiteReader;
    private final ProgressReader progressReader;
    private final PrerequisiteEligibilityAnalyzer eligibilityAnalyzer;

    public RecoveryPlanManagementService(
            RecoveryPlanRepository planRepository,
            RecoveryItemRepository itemRepository,
            RecoveryPlanService generationService,
            SubjectReader subjectReader,
            TopicReader topicReader,
            PrerequisiteReader prerequisiteReader,
            ProgressReader progressReader,
            PrerequisiteEligibilityAnalyzer eligibilityAnalyzer) {

        this.planRepository = planRepository;
        this.itemRepository = itemRepository;
        this.generationService = generationService;
        this.subjectReader = subjectReader;
        this.topicReader = topicReader;
        this.prerequisiteReader = prerequisiteReader;
        this.progressReader = progressReader;
        this.eligibilityAnalyzer = eligibilityAnalyzer;
    }

    @Transactional(readOnly = true)
    public List<RecoveryPlan> getPlans(long studentId) {

        return planRepository.findAllByStudent(studentId);
    }

    @Transactional(readOnly = true)
    public RecoveryPlanDetails getPlan(
            long studentId, long planId) {

        RecoveryPlan plan = planRepository
                .findById(studentId, planId)
                .orElseThrow(() -> notFound("Recovery plan"));

        return new RecoveryPlanDetails(
                plan,
                itemRepository.findByPlanId(
                        studentId, planId));
    }

    @Transactional(readOnly = true)
    public RecoveryResult preview(
            long studentId,
            List<Long> subjectIds) {

        Set<Long> scope =
                resolveScope(studentId, subjectIds);

        verifyAcyclic(studentId);

        RecoveryResult result =
                generationService.generateRecoveryPlan(
                        studentId);

        return new RecoveryResult(
                result.generatedAt(),
                result.activities().stream()
                        .filter(activity ->
                                scope.contains(activity.topicId()))
                        .toList()
        );
    }

    public RecoveryPlanDetails generateAndSave(
            long studentId,
            String title,
            List<Long> subjectIds) {

        validateTitle(title);

        RecoveryResult result =
                preview(studentId, subjectIds);

        Instant now = result.generatedAt();

        long planId = planRepository.insert(
                new RecoveryPlan(
                        0L,
                        studentId,
                        title,
                        RecoveryPlanStatus.DRAFT,
                        now,
                        now
                ));

        for (RecoveryActivity activity :
                result.activities()) {

            DebtAssessment debt =
                    activity.prioritizedDebt().debt();

            String prefix =
                    activity.activityType()
                    == RecoveryActivityType.COMPLETE_TOPIC
                    ? "Complete "
                    : "Revise ";

            String recommendation =
                    activity.explanation();

            if (!activity.eligible()) {

                recommendation +=
                        ". First complete prerequisite topics: "
                        + activity.missingPrerequisiteIds();
            }

            String reasons = debt.reasons().stream()
                    .map(Enum::name)
                    .collect(Collectors.joining(", "));

            itemRepository.insert(
                    new RecoveryItem(
                            0L,
                            studentId,
                            planId,
                            debt.topicId(),
                            prefix + debt.topicName(),
                            recommendation,
                            reasons,
                            activity.priorityKey(),
                            activity.estimatedMinutes(),
                            RecoveryItemStatus.PENDING,
                            null,
                            now,
                            now
                    ));
        }

        return getPlan(studentId, planId);
    }

    public RecoveryPlanDetails recalculate(
            long studentId,
            long planId,
            String title,
            List<Long> subjectIds) {

        RecoveryPlan original =
                getPlan(studentId, planId).plan();

        String revisedTitle =
                title == null || title.isBlank()
                ? original.planTitle()
                : title;

        // Create a new draft without changing history.
        return generateAndSave(
                studentId,
                revisedTitle,
                subjectIds
        );
    }

    public RecoveryPlanDetails updatePlanStatus(
            long studentId,
            long planId,
            RecoveryPlanStatus target) {

        if (target == null) {
            throw invalid("Plan status is required");
        }

        RecoveryPlan plan = planRepository
                .lockById(studentId, planId)
                .orElseThrow(() -> notFound("Recovery plan"));

        RecoveryPlanStatus current = plan.planStatus();

        if (current == target) {
            return getPlan(studentId, planId);
        }

        boolean allowed = switch (current) {

            case DRAFT ->
                    target == RecoveryPlanStatus.ACTIVE
                    || target == RecoveryPlanStatus.ARCHIVED;

            case ACTIVE ->
                    target == RecoveryPlanStatus.COMPLETED
                    || target == RecoveryPlanStatus.ARCHIVED;

            case COMPLETED ->
                    target == RecoveryPlanStatus.ARCHIVED;

            case ARCHIVED -> false;
        };

        if (!allowed) {
            throw conflict(
                    "INVALID_STATE_TRANSITION",
                    "Invalid recovery plan status transition");
        }

        if (target == RecoveryPlanStatus.COMPLETED) {

            boolean unfinished = itemRepository
                    .findByPlanId(studentId, planId)
                    .stream()
                    .anyMatch(RecoveryItem::isActive);

            if (unfinished) {

                throw conflict(
                        "INVALID_STATE_TRANSITION",
                        "Complete or cancel remaining recovery items");
            }
        }

        planRepository.updateStatus(
                studentId,
                planId,
                target,
                Instant.now());

        return getPlan(studentId, planId);
    }

    public RecoveryItem updateItemStatus(
            long studentId,
            long itemId,
            RecoveryItemStatus target) {

        if (target == null) {
            throw invalid("Recovery item status is required");
        }

        RecoveryItem item = itemRepository
                .findById(studentId, itemId)
                .orElseThrow(() -> notFound("Recovery item"));

        RecoveryPlan plan = planRepository
                .lockById(
                        studentId,
                        item.recoveryPlanId())
                .orElseThrow(() -> notFound("Recovery plan"));

        // Read again after acquiring the parent plan lock.
        item = itemRepository
                .findById(studentId, itemId)
                .orElseThrow(() -> notFound("Recovery item"));

        if (item.recoveryStatus() == target) {
            return item;
        }

        if (plan.planStatus() != RecoveryPlanStatus.ACTIVE) {

            throw conflict(
                    "INVALID_STATE_TRANSITION",
                    "Activate the recovery plan before updating items");
        }

        boolean allowed = switch (item.recoveryStatus()) {

            case PENDING ->
                    target == RecoveryItemStatus.IN_PROGRESS
                    || target == RecoveryItemStatus.COMPLETED
                    || target == RecoveryItemStatus.CANCELLED;

            case IN_PROGRESS ->
                    target == RecoveryItemStatus.PENDING
                    || target == RecoveryItemStatus.COMPLETED
                    || target == RecoveryItemStatus.CANCELLED;

            case COMPLETED, CANCELLED -> false;
        };

        if (!allowed) {

            throw conflict(
                    "INVALID_STATE_TRANSITION",
                    "Invalid recovery item status transition");
        }

        if (target == RecoveryItemStatus.IN_PROGRESS
                || target == RecoveryItemStatus.COMPLETED) {

            verifyAcyclic(studentId);

            List<Long> missing =
                    eligibilityAnalyzer.findMissingPrerequisites(
                            studentId,
                            item.topicId(),
                            prerequisiteReader
                                    .findByStudentId(studentId),
                            progressReader
                                    .findStoredByStudentId(studentId));

            if (!missing.isEmpty()) {

                throw conflict(
                        "PREREQUISITE_NOT_SATISFIED",
                        "Complete prerequisite topics first: "
                        + missing);
            }
        }

        Instant now = Instant.now();

        itemRepository.updateStatus(
                studentId, itemId, target, now);

        planRepository.touch(
                studentId,
                item.recoveryPlanId(),
                now);

        // Recovery status is separate from topic mastery.
        return itemRepository
                .findById(studentId, itemId)
                .orElseThrow(() -> notFound("Recovery item"));
    }

    @Transactional(readOnly = true)
    public List<Long> missingPrerequisites(
            long studentId, long topicId) {

        topicReader.findById(studentId, topicId)
                .orElseThrow(() -> notFound("Topic"));

        verifyAcyclic(studentId);

        return eligibilityAnalyzer.findMissingPrerequisites(
                studentId,
                topicId,
                prerequisiteReader.findByStudentId(studentId),
                progressReader.findStoredByStudentId(studentId));
    }

    private Set<Long> resolveScope(
            long studentId,
            List<Long> subjectIds) {

        List<Topic> topics =
                topicReader.findByStudentId(studentId);

        Set<Long> selectedSubjects = new HashSet<>();

        if (subjectIds != null) {

            for (Long subjectId : subjectIds) {

                if (subjectId == null || subjectId <= 0
                        || subjectReader.findById(
                                studentId, subjectId).isEmpty()) {

                    throw invalid("Selected subject was not found");
                }

                selectedSubjects.add(subjectId);
            }
        }

        Set<Long> ownedIds = topics.stream()
                .map(Topic::topicId)
                .collect(Collectors.toSet());

        Set<Long> scope = topics.stream()
                .filter(topic ->
                        selectedSubjects.isEmpty()
                        || selectedSubjects.contains(
                                topic.subjectId()))
                .map(Topic::topicId)
                .collect(Collectors.toSet());

        Map<Long, List<Long>> reverse = new HashMap<>();

        for (TopicPrerequisite edge :
                prerequisiteReader.findByStudentId(studentId)) {

            if (ownedIds.contains(edge.prerequisiteTopicId())
                    && ownedIds.contains(edge.dependentTopicId())) {

                reverse.computeIfAbsent(
                        edge.dependentTopicId(),
                        key -> new java.util.ArrayList<>())
                        .add(edge.prerequisiteTopicId());
            }
        }

        var queue = new ArrayDeque<Long>(scope);

        while (!queue.isEmpty()) {

            for (long parent :
                    reverse.getOrDefault(
                            queue.remove(), List.of())) {

                if (scope.add(parent)) {
                    queue.add(parent);
                }
            }
        }

        return scope;
    }

    private void verifyAcyclic(long studentId) {

        Map<Long, Integer> indegree = new HashMap<>();
        Map<Long, List<Long>> forward = new HashMap<>();

        for (Topic topic :
                topicReader.findByStudentId(studentId)) {

            indegree.put(topic.topicId(), 0);
        }

        for (TopicPrerequisite edge :
                prerequisiteReader.findByStudentId(studentId)) {

            long from = edge.prerequisiteTopicId();
            long to = edge.dependentTopicId();

            if (!indegree.containsKey(from)
                    || !indegree.containsKey(to)) {
                continue;
            }

            forward.computeIfAbsent(
                    from, key -> new java.util.ArrayList<>())
                    .add(to);

            indegree.merge(to, 1, Integer::sum);
        }

        var queue = new ArrayDeque<Long>();

        indegree.forEach((id, degree) -> {

            if (degree == 0) {
                queue.add(id);
            }
        });

        int processed = 0;

        while (!queue.isEmpty()) {

            long id = queue.remove();
            processed++;

            for (long dependent :
                    forward.getOrDefault(id, List.of())) {

                int degree = indegree.merge(
                        dependent, -1, Integer::sum);

                if (degree == 0) {
                    queue.add(dependent);
                }
            }
        }

        if (processed != indegree.size()) {

            throw conflict(
                    "CIRCULAR_DEPENDENCY",
                    "Circular prerequisite relationships detected");
        }
    }

    private void validateTitle(String title) {

        if (title == null || title.isBlank()
                || title.strip().codePointCount(
                        0, title.strip().length()) > 200) {

            throw invalid(
                    "Plan title must contain 1 to 200 characters");
        }
    }

    private DebtServiceException invalid(String message) {

        return new DebtServiceException(
                "VALIDATION_ERROR",
                message,
                HttpStatus.BAD_REQUEST);
    }

    private DebtServiceException notFound(String resource) {

        return new DebtServiceException(
                "RESOURCE_NOT_FOUND",
                resource + " was not found",
                HttpStatus.NOT_FOUND);
    }

    private DebtServiceException conflict(
            String code, String message) {

        return new DebtServiceException(
                code, message, HttpStatus.CONFLICT);
    }
}