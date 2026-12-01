package com.studyroute.backend.features.debtdetector.service;

import com.studyroute.backend.common.contract.TopicReader;
import com.studyroute.backend.common.contract.PrerequisiteReader;
import com.studyroute.backend.common.contract.ProgressReader;
import com.studyroute.backend.features.debtdetector.algorithm.RecoveryPlanGenerator;
import com.studyroute.backend.features.debtdetector.model.RecoveryResult;
import com.studyroute.backend.features.debtdetector.repository.AcademicTaskRepository;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RecoveryPlanService {

    private final TopicReader topicReader;
    private final PrerequisiteReader prerequisiteReader;
    private final ProgressReader progressReader;
    private final AcademicTaskRepository taskRepository;
    private final RecoveryPlanGenerator generator;

    public RecoveryPlanService(
            TopicReader topicReader,
            PrerequisiteReader prerequisiteReader,
            ProgressReader progressReader,
            AcademicTaskRepository taskRepository,
            RecoveryPlanGenerator generator) {

        this.topicReader = topicReader;
        this.prerequisiteReader = prerequisiteReader;
        this.progressReader = progressReader;
        this.taskRepository = taskRepository;
        this.generator = generator;
    }

    public RecoveryResult generateRecoveryPlan(long studentId) {

        if (studentId <= 0) {
            throw new IllegalArgumentException(
                    "Student ID must be positive");
        }

        return generator.generate(
                studentId,
                topicReader.findByStudentId(studentId),
                prerequisiteReader.findByStudentId(studentId),
                progressReader.findStoredByStudentId(studentId),
                taskRepository.findAllByStudent(studentId),
                Instant.now()
        );
    }
}