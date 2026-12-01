package com.studyroute.backend.features.debtdetector.service;

import com.studyroute.backend.common.contract.TopicReader;
import com.studyroute.backend.common.contract.PrerequisiteReader;
import com.studyroute.backend.common.contract.ProgressReader;

import com.studyroute.backend.common.model.Topic;
import com.studyroute.backend.common.model.TopicPrerequisite;
import com.studyroute.backend.common.model.TopicProgress;

import com.studyroute.backend.features.debtdetector.algorithm.LearningDebtDetector;
import com.studyroute.backend.features.debtdetector.model.DebtAssessment;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Connects the Learning Debt Detection algorithm
 * with shared student academic information.
 */
@Service
@Transactional(readOnly = true)
public class LearningDebtService {

    private final TopicReader topicReader;
    private final PrerequisiteReader prerequisiteReader;
    private final ProgressReader progressReader;
    private final LearningDebtDetector debtDetector;

    public LearningDebtService(
            TopicReader topicReader,
            PrerequisiteReader prerequisiteReader,
            ProgressReader progressReader,
            LearningDebtDetector debtDetector) {

        this.topicReader = topicReader;
        this.prerequisiteReader = prerequisiteReader;
        this.progressReader = progressReader;
        this.debtDetector = debtDetector;
    }

    /**
     * Retrieves all detected learning debt
     * for the specified student.
     */
    public List<DebtAssessment> detectLearningDebt(
            long studentId) {

        if (studentId <= 0) {
            throw new IllegalArgumentException(
                    "Student ID must be positive");
        }

        // Retrieve all student-owned topics.
        List<Topic> topics =
                topicReader.findByStudentId(studentId);

        // Retrieve prerequisite relationships.
        List<TopicPrerequisite> prerequisites =
                prerequisiteReader.findByStudentId(
                        studentId);

        // Retrieve persisted learning progress.
        List<TopicProgress> progressRecords =
                progressReader.findStoredByStudentId(
                        studentId);

        // Execute the learning debt algorithm.
        return debtDetector.detect(
                studentId,
                topics,
                prerequisites,
                progressRecords
        );
    }
}