package com.studyroute.backend.common.contract;

import com.studyroute.backend.common.model.Topic;
import java.util.List;
import java.util.Optional;

/** Read-only internal contract. Student identity must come from a trusted caller. */
public interface TopicReader {
    List<Topic> findByStudentId(long studentId);
    Optional<Topic> findById(long studentId, long topicId);
    List<Topic> findBySubjectId(long studentId, long subjectId);
}
