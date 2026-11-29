package com.studyroute.backend.common.controller;

import com.studyroute.backend.common.contract.SubjectReader;
import com.studyroute.backend.common.service.ProgressService;
import com.studyroute.backend.common.service.ProgressServiceException;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Initial dashboard endpoint. Feature-specific summaries are added after integration. */
@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
    private final SubjectReader subjects;
    private final ProgressService progress;

    public DashboardController(SubjectReader subjects, ProgressService progress) {
        this.subjects = subjects;
        this.progress = progress;
    }

    public record SubjectSummary(long subjectId, String subjectName, long totalTopics,
            long completedTopics, long inProgressTopics, long notStartedTopics,
            BigDecimal completionPercentage) {}
    public record Success<T>(boolean success, String message, T data) {}

    @GetMapping("/subjects")
    @Transactional(readOnly = true)
    public ResponseEntity<Success<List<SubjectSummary>>> subjects(@AuthenticationPrincipal Long studentId) {
        if (studentId == null || studentId <= 0)
            throw new ProgressServiceException("AUTHENTICATION_REQUIRED", "Authentication required");
        // Reuse the same progress calculation as the subject progress endpoint.
        var result = subjects.findByStudentId(studentId).stream().map(subject -> {
            var p = progress.getSubjectProgress(studentId, subject.subjectId());
            return new SubjectSummary(subject.subjectId(), subject.subjectName(), p.totalTopics(),
                    p.completedTopics(), p.inProgressTopics(), p.notStartedTopics(), p.completionPercentage());
        }).toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new Success<>(true, "Subject progress summaries retrieved", result));
    }
}
