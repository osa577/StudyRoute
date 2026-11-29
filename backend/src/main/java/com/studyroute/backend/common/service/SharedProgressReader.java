package com.studyroute.backend.common.service;

import com.studyroute.backend.common.contract.ProgressReader;
import com.studyroute.backend.common.model.TopicProgress;
import com.studyroute.backend.common.repository.TopicProgressRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/** Adapter reusing the canonical progress implementation; no duplicate progress SQL. */
@Service
public class SharedProgressReader implements ProgressReader {
    private final ProgressService progress;
    private final TopicProgressRepository repository;
    public SharedProgressReader(ProgressService progress, TopicProgressRepository repository) {
        this.progress = progress;
        this.repository = repository;
    }
    @Override
    public ProgressService.ProgressView getTopicProgress(long studentId, long topicId) {
        return progress.getTopicProgress(studentId, topicId);
    }
    @Override
    public List<TopicProgress> findStoredByStudentId(long studentId) {
        return repository.findAllByStudentId(studentId);
    }
    @Override
    public List<TopicProgress> findStoredBySubjectId(long studentId, long subjectId) {
        return repository.findAllBySubjectId(studentId, subjectId);
    }
}
