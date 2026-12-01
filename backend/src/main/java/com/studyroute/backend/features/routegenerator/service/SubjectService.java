package com.studyroute.backend.features.routegenerator.service;

import com.studyroute.backend.common.model.Subject;
import com.studyroute.backend.features.routegenerator.repository.*;
import java.time.Instant;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import static com.studyroute.backend.features.routegenerator.service.RouteServiceException.*;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class SubjectService {
    private final SubjectRepository subjects;
    private final RouteDataRepository data;
    public SubjectService(SubjectRepository subjects, RouteDataRepository data) {
        this.subjects = subjects; this.data = data;
    }
    @Transactional(readOnly = true)
    public List<Subject> findAll(long studentId) { requireId(studentId); return subjects.findAllByStudentId(studentId); }
    @Transactional(readOnly = true)
    public Subject findById(long studentId, long subjectId) {
        requireId(studentId); requireId(subjectId);
        return subjects.findById(studentId, subjectId).orElseThrow(RouteServiceException::missing);
    }
    public Subject create(long studentId, String name, String description) {
        requireId(studentId); validateText(name, description); lock(studentId);
        try {
            long id = subjects.create(studentId, name, description, Instant.now());
            return findById(studentId, id);
        } catch (DuplicateKeyException ex) { throw duplicate(); }
    }
    public Subject update(long studentId, long subjectId, String name, String description) {
        requireId(studentId); requireId(subjectId); validateText(name, description); lock(studentId);
        findById(studentId, subjectId);
        try {
            subjects.update(studentId, subjectId, name, description, Instant.now());
            return findById(studentId, subjectId);
        } catch (DuplicateKeyException ex) { throw duplicate(); }
    }
    public void delete(long studentId, long subjectId) {
        requireId(studentId); requireId(subjectId); lock(studentId);
        try { if (subjects.delete(studentId, subjectId) == 0) throw missing(); }
        catch (DataIntegrityViolationException ex) { throw inUse(); }
    }
    private void lock(long studentId) { if (!data.lockStudent(studentId)) throw missing(); }
}
