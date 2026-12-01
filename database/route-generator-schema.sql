-- StudyRoute: provisional route-generator schema for local development.
-- Based on Phase 3 relational schema and data dictionary (draft v1.0).
-- Run setup.sql first, then run this script using an authorized schema administrator.
-- Shared students and topic_progress definitions are provisional until team review.
-- No seed data, credentials, DROP, ALTER, or destructive reset operations.
-- If any target table already exists, inspect its definition before running;
-- IF NOT EXISTS does not migrate or validate an existing table.
-- Application supplies UTC DATETIME values explicitly.

USE studyroute;

CREATE TABLE IF NOT EXISTS students (
    student_id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    timezone VARCHAR(100) NOT NULL DEFAULT 'Asia/Colombo',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (student_id),
    CONSTRAINT uk_students_email UNIQUE (email),
    CONSTRAINT ck_students_full_name CHECK (CHAR_LENGTH(TRIM(full_name)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS subjects (
    subject_id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    subject_name VARCHAR(150) NOT NULL,
    description TEXT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (subject_id),
    CONSTRAINT uk_subjects_owner_id UNIQUE (student_id, subject_id),
    CONSTRAINT uk_subjects_owner_name UNIQUE (student_id, subject_name),
    CONSTRAINT ck_subjects_name CHECK (CHAR_LENGTH(TRIM(subject_name)) > 0),
    CONSTRAINT fk_subjects_student FOREIGN KEY (student_id)
        REFERENCES students(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS topics (
    topic_id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    topic_name VARCHAR(150) NOT NULL,
    description TEXT NULL,
    estimated_minutes INT NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (topic_id),
    CONSTRAINT uk_topics_owner_id UNIQUE (student_id, topic_id),
    CONSTRAINT uk_topics_owner_subject_id UNIQUE (student_id, subject_id, topic_id),
    CONSTRAINT uk_topics_owner_subject_name UNIQUE (student_id, subject_id, topic_name),
    CONSTRAINT ck_topics_name CHECK (CHAR_LENGTH(TRIM(topic_name)) > 0),
    CONSTRAINT ck_topics_duration CHECK (estimated_minutes > 0),
    CONSTRAINT fk_topics_student FOREIGN KEY (student_id)
        REFERENCES students(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_topics_subject FOREIGN KEY (student_id, subject_id)
        REFERENCES subjects(student_id, subject_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS topic_prerequisites (
    student_id BIGINT NOT NULL,
    prerequisite_topic_id BIGINT NOT NULL,
    dependent_topic_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (student_id, prerequisite_topic_id, dependent_topic_id),
    KEY idx_prerequisites_dependent (student_id, dependent_topic_id),
    CONSTRAINT ck_prerequisites_no_self CHECK (prerequisite_topic_id <> dependent_topic_id),
    CONSTRAINT fk_prerequisites_student FOREIGN KEY (student_id)
        REFERENCES students(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_prerequisites_required FOREIGN KEY (student_id, prerequisite_topic_id)
        REFERENCES topics(student_id, topic_id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_prerequisites_dependent FOREIGN KEY (student_id, dependent_topic_id)
        REFERENCES topics(student_id, topic_id) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS topic_progress (
    student_id BIGINT NOT NULL,
    topic_id BIGINT NOT NULL,
    completion_status VARCHAR(30) NOT NULL DEFAULT 'NOT_STARTED',
    confidence_level TINYINT UNSIGNED NULL DEFAULT NULL,
    completed_at DATETIME NULL DEFAULT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (student_id, topic_id),
    KEY idx_progress_completion (student_id, completion_status),
    CONSTRAINT ck_progress_status CHECK (completion_status IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED')),
    CONSTRAINT ck_progress_confidence CHECK (confidence_level BETWEEN 0 AND 100),
    CONSTRAINT ck_progress_completed_at CHECK (
        (completion_status = 'COMPLETED' AND completed_at IS NOT NULL)
        OR (completion_status <> 'COMPLETED' AND completed_at IS NULL)
    ),
    CONSTRAINT fk_progress_student FOREIGN KEY (student_id)
        REFERENCES students(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_progress_topic FOREIGN KEY (student_id, topic_id)
        REFERENCES topics(student_id, topic_id) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Multi-edge cycles must be prevented by the Java service in a transaction
-- using a consistent student-level lock; SQL foreign keys do not enforce acyclicity.
-- Missing progress rows are treated as NOT_STARTED by the application.
-- No separate persisted learning-route table is required by the current draft.
