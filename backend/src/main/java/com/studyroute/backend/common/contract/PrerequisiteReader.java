package com.studyroute.backend.common.contract;

import com.studyroute.backend.common.model.TopicPrerequisite;
import java.util.List;

/** Directed prerequisite edges for a single student, including cross-subject edges. */
public interface PrerequisiteReader {
    List<TopicPrerequisite> findByStudentId(long studentId);
}
