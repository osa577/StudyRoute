package com.studyroute.backend.common.controller;

import com.studyroute.backend.common.model.enums.CompletionStatus;
import com.studyroute.backend.common.service.ProgressService;
import com.studyroute.backend.common.service.ProgressService.ProgressPatch;
import com.studyroute.backend.common.service.ProgressService.ProgressView;
import com.studyroute.backend.common.service.ProgressService.SubjectProgressSummary;
import com.studyroute.backend.common.service.ProgressService.OverallProgressSummary;
import com.studyroute.backend.common.service.ProgressServiceException;
import java.math.BigInteger;
import java.util.Map;
import java.util.Set;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Shared progress endpoints. The student identity is supplied only by Spring Security. */
@RestController
@RequestMapping("/api/v1")
public class SharedProgressController {
    private static final Set<String> PATCH_FIELDS = Set.of("completionStatus", "confidenceLevel");
    private final ProgressService progress;

    public SharedProgressController(ProgressService progress) {
        this.progress = progress;
    }

    public record Success<T>(boolean success, String message, T data) {}

    @GetMapping("/topics/{topicId}/progress")
    public ResponseEntity<Success<ProgressView>> topic(@AuthenticationPrincipal Long studentId,
            @PathVariable("topicId") long topicId) {
        return ok("Topic progress retrieved", progress.getTopicProgress(requireStudent(studentId), topicId));
    }

    @PatchMapping("/topics/{topicId}/progress")
    public ResponseEntity<Success<ProgressView>> update(@AuthenticationPrincipal Long studentId,
            @PathVariable("topicId") long topicId, @RequestBody Map<String, Object> body) {
        long owner = requireStudent(studentId);
        return ok("Topic progress updated", progress.updateTopicProgress(owner, topicId, parsePatch(body)));
    }

    @GetMapping("/progress/subjects/{subjectId}")
    public ResponseEntity<Success<SubjectProgressSummary>> subject(@AuthenticationPrincipal Long studentId,
            @PathVariable("subjectId") long subjectId) {
        return ok("Subject progress retrieved", progress.getSubjectProgress(requireStudent(studentId), subjectId));
    }

    @GetMapping("/progress/overall")
    public ResponseEntity<Success<OverallProgressSummary>> overall(@AuthenticationPrincipal Long studentId) {
        return ok("Overall progress retrieved", progress.getOverallProgress(requireStudent(studentId)));
    }

    // Presence checks preserve the distinction between omission and explicit null.
    static ProgressPatch parsePatch(Map<String, Object> body) {
        if (body == null || !PATCH_FIELDS.containsAll(body.keySet()))
            throw invalid("Only completionStatus and confidenceLevel are supported");
        boolean statusPresent = body.containsKey("completionStatus");
        boolean confidencePresent = body.containsKey("confidenceLevel");
        CompletionStatus status = null;
        Integer confidence = null;
        if (statusPresent) {
            if (!(body.get("completionStatus") instanceof String value))
                throw invalid("Completion status must be NOT_STARTED, IN_PROGRESS or COMPLETED");
            try {
                status = CompletionStatus.valueOf(value);
            } catch (IllegalArgumentException ex) {
                throw invalid("Completion status must be NOT_STARTED, IN_PROGRESS or COMPLETED");
            }
        }
        if (confidencePresent && body.get("confidenceLevel") != null) {
            Object value = body.get("confidenceLevel");
            // Reject string/decimal/boolean coercions; accept only integral JSON numbers.
            if (!(value instanceof Integer || value instanceof Long || value instanceof BigInteger
                    || value instanceof Short || value instanceof Byte))
                throw invalid("Confidence must be an integer between 0 and 100 or null");
            BigInteger number = new BigInteger(value.toString());
            if (number.signum() < 0 || number.compareTo(BigInteger.valueOf(100)) > 0)
                throw invalid("Confidence must be between 0 and 100 or null");
            confidence = number.intValue();
        }
        return new ProgressPatch(statusPresent, status, confidencePresent, confidence);
    }

    private static long requireStudent(Long studentId) {
        if (studentId == null || studentId <= 0)
            throw new ProgressServiceException("AUTHENTICATION_REQUIRED", "Authentication required");
        return studentId;
    }

    private static ProgressServiceException invalid(String message) {
        return new ProgressServiceException("VALIDATION_ERROR", message);
    }

    private static <T> ResponseEntity<Success<T>> ok(String message, T data) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Success<>(true, message, data));
    }
}
