package com.studyroute.backend.features.routegenerator.service;

import com.studyroute.backend.common.model.Topic;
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
public class TopicService {
    private final TopicRepository topics;
    private final SubjectRepository subjects;
    private final RouteDataRepository data;
    public TopicService(TopicRepository topics, SubjectRepository subjects, RouteDataRepository data) {
        this.topics = topics; this.subjects = subjects; this.data = data;
    }
    @Transactional(readOnly = true)
    public List<Topic> findAll(long studentId) { requireId(studentId); return topics.findAllByStudentId(studentId); }
    @Transactional(readOnly = true)
    public List<Topic> findBySubject(long studentId, long subjectId) {
        requireId(studentId); requireId(subjectId);
        subjects.findById(studentId, subjectId).orElseThrow(RouteServiceException::missing);
        return topics.findAllBySubjectId(studentId, subjectId);
    }
    @Transactional(readOnly = true)
    public Topic findById(long studentId, long topicId) {
        requireId(studentId); requireId(topicId);
        return topics.findById(studentId, topicId).orElseThrow(RouteServiceException::missing);
    }
    public Topic create(long studentId, long subjectId, String name, String description, int minutes) {
        requireId(studentId); requireId(subjectId); validate(name, description, minutes); lock(studentId);
        subjects.findById(studentId, subjectId).orElseThrow(RouteServiceException::missing);
        try {
            long id = topics.create(studentId, subjectId, name, description, minutes, Instant.now());
            return findById(studentId, id);
        } catch (DuplicateKeyException ex) { throw duplicate(); }
    }
    public Topic update(long studentId, long topicId, String name, String description, int minutes) {
        requireId(studentId); requireId(topicId); validate(name, description, minutes); lock(studentId);
        Topic existing = findById(studentId, topicId);
        try {
            topics.update(studentId, existing.subjectId(), topicId, name, description, minutes, Instant.now());
            return findById(studentId, topicId);
        } catch (DuplicateKeyException ex) { throw duplicate(); }
    }
    public void delete(long studentId, long topicId) {
        requireId(studentId); requireId(topicId); lock(studentId);
        try { if (topics.delete(studentId, topicId) == 0) throw missing(); }
        catch (DataIntegrityViolationException ex) { throw inUse(); }
    }
    private void lock(long studentId) { if (!data.lockStudent(studentId)) throw missing(); }
    private static void validate(String name, String description, int minutes) {
        validateText(name, description);
        if (minutes <= 0) throw invalid("Estimated minutes must be positive");
    }
}
