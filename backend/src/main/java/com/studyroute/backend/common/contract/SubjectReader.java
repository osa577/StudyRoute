package com.studyroute.backend.common.contract;

import com.studyroute.backend.common.model.Subject;
import java.util.List;
import java.util.Optional;

/** Read-only internal contract. Student identity must come from a trusted caller. */
public interface SubjectReader {
    List<Subject> findByStudentId(long studentId);
    Optional<Subject> findById(long studentId, long subjectId);
}
