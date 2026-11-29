package com.studyroute.backend.common.contract;

import com.studyroute.backend.common.model.TopicProgress;
import com.studyroute.backend.common.service.ProgressService.ProgressView;
import java.util.List;

/** Shared read access only. All writes must go through ProgressService. */
public interface ProgressReader {
    /** Logical progress: missing row means NOT_STARTED, unknown confidence is null. */
    ProgressView getTopicProgress(long studentId, long topicId);

    /** Persisted rows only; join with owned topics to include NOT_STARTED defaults. */
    List<TopicProgress> findStoredByStudentId(long studentId);
    List<TopicProgress> findStoredBySubjectId(long studentId, long subjectId);
}
