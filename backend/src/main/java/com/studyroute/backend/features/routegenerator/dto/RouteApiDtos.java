package com.studyroute.backend.features.routegenerator.dto;

import jakarta.validation.constraints.*;
import java.util.List;
import com.studyroute.backend.common.model.Subject;
import com.studyroute.backend.common.model.TopicPrerequisite;

/** Feature-specific wire models; never serialize internal student ownership fields. */
public final class RouteApiDtos {
    private RouteApiDtos() {}
    public record Success<T>(boolean success, String message, T data) {}
    public record ErrorBody(String code, String message, List<?> details) {}
    public record Failure(boolean success, ErrorBody error, String timestamp) {}
    public record SubjectRequest(@NotBlank String subjectName, String description) {}
    public record TopicRequest(@NotBlank String topicName, String description,
                               @NotNull @Positive Integer estimatedMinutes) {}
    public record PrerequisiteRequest(@NotNull @Positive Long prerequisiteTopicId,
                                      @NotNull @Positive Long dependentTopicId) {}
    public record GenerateRequest(@NotNull List<@NotNull @Positive Long> subjectIds,
                                  @NotNull Boolean includeCompleted) {}
    public record SubjectResponse(long subjectId, String subjectName, String description) {
        public static SubjectResponse from(Subject s) {
            return new SubjectResponse(s.subjectId(), s.subjectName(), s.description());
        }
    }
    public record TopicResponse(long topicId, long subjectId, String topicName,
                                String description, int estimatedMinutes,
                                String completionStatus, Integer confidenceLevel) {}
    public record EdgeResponse(long prerequisiteTopicId, long dependentTopicId) {
        public static EdgeResponse from(TopicPrerequisite e) {
            return new EdgeResponse(e.prerequisiteTopicId(), e.dependentTopicId());
        }
    }
    public static <T> Success<T> ok(String message, T data) { return new Success<>(true, message, data); }
}
