package com.studyroute.backend.features.debtdetector.controller;

import com.studyroute.backend.features.debtdetector.dto.AcademicTaskDtos.TaskRequest;
import com.studyroute.backend.features.debtdetector.dto.AcademicTaskDtos.TaskResponse;
import com.studyroute.backend.features.debtdetector.dto.AcademicTaskDtos.StatusRequest;
import com.studyroute.backend.features.debtdetector.model.TaskStatus;
import com.studyroute.backend.features.debtdetector.service.AcademicTaskService;
import com.studyroute.backend.features.debtdetector.service.DebtServiceException;

import java.net.URI;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/academic-tasks")
public class AcademicTaskController {

    private final AcademicTaskService service;

    public AcademicTaskController(AcademicTaskService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<?> getTasks(
            @AuthenticationPrincipal Long studentId,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) TaskStatus status) {

        var tasks = service.getTasks(
                requireStudent(studentId),
                subjectId,
                status
        ).stream()
                .map(TaskResponse::from)
                .toList();

        return ResponseEntity.ok(success(
                "Academic tasks retrieved successfully",
                tasks
        ));
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<?> getTask(
            @AuthenticationPrincipal Long studentId,
            @PathVariable long taskId) {

        var task = service.getTask(
                requireStudent(studentId),
                taskId
        );

        return ResponseEntity.ok(success(
                "Academic task retrieved successfully",
                TaskResponse.from(task)
        ));
    }

    @PostMapping
    public ResponseEntity<?> createTask(
            @AuthenticationPrincipal Long studentId,
            @RequestBody TaskRequest request) {

        var task = service.createTask(
                requireStudent(studentId),
                request
        );

        URI location = URI.create(
                "/api/v1/academic-tasks/" + task.taskId()
        );

        return ResponseEntity.created(location)
                .body(success(
                        "Academic task created successfully",
                        TaskResponse.from(task)
                ));
    }

    @PutMapping("/{taskId}")
    public ResponseEntity<?> updateTask(
            @AuthenticationPrincipal Long studentId,
            @PathVariable long taskId,
            @RequestBody TaskRequest request) {

        var task = service.updateTask(
                requireStudent(studentId),
                taskId,
                request
        );

        return ResponseEntity.ok(success(
                "Academic task updated successfully",
                TaskResponse.from(task)
        ));
    }

    @PatchMapping("/{taskId}/status")
    public ResponseEntity<?> updateStatus(
            @AuthenticationPrincipal Long studentId,
            @PathVariable long taskId,
            @RequestBody StatusRequest request) {

        var task = service.updateStatus(
                requireStudent(studentId),
                taskId,
                request.taskStatus()
        );

        return ResponseEntity.ok(success(
                "Academic task status updated successfully",
                TaskResponse.from(task)
        ));
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<Void> deleteTask(
            @AuthenticationPrincipal Long studentId,
            @PathVariable long taskId) {

        service.deleteTask(
                requireStudent(studentId),
                taskId
        );

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/upcoming")
    public ResponseEntity<?> getUpcomingTasks(
            @AuthenticationPrincipal Long studentId,
            @RequestParam(defaultValue = "7") int days) {

        var tasks = service.getUpcomingTasks(
                requireStudent(studentId),
                days
        ).stream()
                .map(TaskResponse::from)
                .toList();

        return ResponseEntity.ok(success(
                "Upcoming tasks retrieved successfully",
                tasks
        ));
    }

    @GetMapping("/overdue")
    public ResponseEntity<?> getOverdueTasks(
            @AuthenticationPrincipal Long studentId) {

        var tasks = service.getOverdueTasks(
                requireStudent(studentId)
        ).stream()
                .map(TaskResponse::from)
                .toList();

        return ResponseEntity.ok(success(
                "Overdue tasks retrieved successfully",
                tasks
        ));
    }

    @GetMapping("/prioritized")
    public ResponseEntity<?> getPrioritizedTasks(
            @AuthenticationPrincipal Long studentId) {

        var tasks = service.getPrioritizedTasks(
                requireStudent(studentId)
        ).stream()
                .map(TaskResponse::from)
                .toList();

        return ResponseEntity.ok(success(
                "Prioritized tasks retrieved successfully",
                tasks
        ));
    }

    private long requireStudent(Long studentId) {

        if (studentId == null || studentId <= 0) {

            throw new DebtServiceException(
                    "AUTHENTICATION_REQUIRED",
                    "Authentication required",
                    HttpStatus.UNAUTHORIZED
            );
        }

        return studentId;
    }

    private Map<String, Object> success(
            String message,
            Object data) {

        return Map.of(
                "success", true,
                "message", message,
                "data", data
        );
    }
}