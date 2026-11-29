-- StudyRoute: shared 13-table schema, proposed physical implementation.
-- Source: reviewed relational-database-schema.md and data-dictionary.md;
-- retain the existing five route-generator table definitions unchanged.
-- MariaDB 10.11.19 target. Run setup.sql first for a fresh database.
-- Back up existing database and verify table definitions before execution.
-- IF NOT EXISTS is not a migration or schema validator. No DROP or ALTER.
-- Application supplies UTC DATETIME values explicitly.
-- Local availability TIME columns retain the reviewed design; repositories
-- convert integer minute boundaries explicitly, including end of day 24:00:00.
-- Cross-row validation and transaction locks remain application responsibilities.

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


-- Appu: academic tasks and recovery plans/items.
CREATE TABLE IF NOT EXISTS academic_tasks (
    task_id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    topic_id BIGINT NULL DEFAULT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NULL,
    task_type VARCHAR(30) NOT NULL,
    deadline DATETIME NULL DEFAULT NULL,
    priority_level TINYINT UNSIGNED NOT NULL DEFAULT 3,
    estimated_minutes INT NOT NULL,
    task_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    completed_at DATETIME NULL DEFAULT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (task_id),
    CONSTRAINT uk_tasks_owner_id UNIQUE (student_id, task_id),
    KEY idx_tasks_status_deadline (student_id, task_status, deadline),
    CONSTRAINT ck_tasks_title CHECK (CHAR_LENGTH(TRIM(title)) > 0),
    CONSTRAINT ck_tasks_type CHECK (task_type IN ('ASSIGNMENT','EXAMINATION','STUDY','REVISION','OTHER')),
    CONSTRAINT ck_tasks_status CHECK (task_status IN ('PENDING','IN_PROGRESS','COMPLETED','CANCELLED')),
    CONSTRAINT ck_tasks_priority CHECK (priority_level BETWEEN 1 AND 5),
    CONSTRAINT ck_tasks_duration CHECK (estimated_minutes > 0),
    CONSTRAINT ck_tasks_deadline CHECK (task_type NOT IN ('ASSIGNMENT','EXAMINATION') OR deadline IS NOT NULL),
    CONSTRAINT fk_tasks_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tasks_subject FOREIGN KEY (student_id, subject_id) REFERENCES subjects(student_id, subject_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tasks_topic FOREIGN KEY (student_id, subject_id, topic_id) REFERENCES topics(student_id, subject_id, topic_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS recovery_plans (
    recovery_plan_id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    plan_title VARCHAR(200) NOT NULL,
    plan_status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    generated_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (recovery_plan_id),
    CONSTRAINT uk_recovery_plans_owner_id UNIQUE (student_id, recovery_plan_id),
    KEY idx_recovery_plans_status (student_id, plan_status),
    CONSTRAINT ck_recovery_plans_title CHECK (CHAR_LENGTH(TRIM(plan_title)) > 0),
    CONSTRAINT ck_recovery_plans_status CHECK (plan_status IN ('DRAFT','ACTIVE','COMPLETED','ARCHIVED')),
    CONSTRAINT fk_recovery_plans_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS recovery_items (
    recovery_item_id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    recovery_plan_id BIGINT NOT NULL,
    topic_id BIGINT NOT NULL,
    activity_title VARCHAR(200) NOT NULL,
    recommendation TEXT NOT NULL,
    debt_reason TEXT NOT NULL,
    priority_key INT NOT NULL,
    estimated_minutes INT NOT NULL,
    recovery_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    completed_at DATETIME NULL DEFAULT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (recovery_item_id),
    CONSTRAINT uk_recovery_items_owner_id UNIQUE (student_id, recovery_item_id),
    KEY idx_recovery_items_priority (student_id, recovery_plan_id, priority_key),
    CONSTRAINT ck_recovery_items_duration CHECK (estimated_minutes > 0),
    CONSTRAINT ck_recovery_items_status CHECK (recovery_status IN ('PENDING','IN_PROGRESS','COMPLETED','CANCELLED')),
    CONSTRAINT fk_recovery_items_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_recovery_items_plan FOREIGN KEY (student_id, recovery_plan_id) REFERENCES recovery_plans(student_id, recovery_plan_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_recovery_items_topic FOREIGN KEY (student_id, topic_id) REFERENCES topics(student_id, topic_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Samarathunga: availability, scheduling and simulation.
CREATE TABLE IF NOT EXISTS study_availability (
    availability_id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    available_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    is_preferred BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (availability_id),
    CONSTRAINT uk_availability_period UNIQUE (student_id, available_date, start_time, end_time),
    CONSTRAINT ck_availability_bounds CHECK (TIME_TO_SEC(start_time) >= 0 AND TIME_TO_SEC(end_time) <= 86400 AND start_time < end_time),
    CONSTRAINT ck_availability_minutes CHECK (SECOND(start_time) = 0 AND SECOND(end_time) = 0),
    CONSTRAINT ck_availability_preferred CHECK (is_preferred IN (0,1)),
    CONSTRAINT fk_availability_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS study_schedules (
    schedule_id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    schedule_name VARCHAR(200) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    schedule_status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    version INT NOT NULL DEFAULT 1,
    generated_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (schedule_id),
    CONSTRAINT uk_schedules_owner_id UNIQUE (student_id, schedule_id),
    KEY idx_schedules_status (student_id, schedule_status),
    CONSTRAINT ck_schedules_dates CHECK (start_date <= end_date),
    CONSTRAINT ck_schedules_version CHECK (version >= 1),
    CONSTRAINT ck_schedules_status CHECK (schedule_status IN ('DRAFT','ACTIVE','ARCHIVED')),
    CONSTRAINT fk_schedules_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS study_sessions (
    session_id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    schedule_id BIGINT NOT NULL,
    topic_id BIGINT NULL DEFAULT NULL,
    task_id BIGINT NULL DEFAULT NULL,
    recovery_item_id BIGINT NULL DEFAULT NULL,
    starts_at DATETIME NOT NULL,
    ends_at DATETIME NOT NULL,
    session_status VARCHAR(30) NOT NULL DEFAULT 'PLANNED',
    completed_at DATETIME NULL DEFAULT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (session_id),
    CONSTRAINT uk_sessions_owner_id UNIQUE (student_id, session_id),
    KEY idx_sessions_schedule_start (student_id, schedule_id, starts_at),
    CONSTRAINT ck_sessions_times CHECK (starts_at < ends_at),
    CONSTRAINT ck_sessions_activity CHECK ((topic_id IS NOT NULL) + (task_id IS NOT NULL) + (recovery_item_id IS NOT NULL) = 1),
    CONSTRAINT ck_sessions_status CHECK (session_status IN ('PLANNED','COMPLETED','MISSED','CANCELLED')),
    CONSTRAINT fk_sessions_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sessions_schedule FOREIGN KEY (student_id, schedule_id) REFERENCES study_schedules(student_id, schedule_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sessions_topic FOREIGN KEY (student_id, topic_id) REFERENCES topics(student_id, topic_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sessions_task FOREIGN KEY (student_id, task_id) REFERENCES academic_tasks(student_id, task_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sessions_recovery FOREIGN KEY (student_id, recovery_item_id) REFERENCES recovery_items(student_id, recovery_item_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS simulation_scenarios (
    scenario_id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    base_schedule_id BIGINT NOT NULL,
    accepted_schedule_id BIGINT NULL DEFAULT NULL,
    base_schedule_version INT NOT NULL,
    scenario_name VARCHAR(200) NOT NULL,
    scenario_type VARCHAR(30) NOT NULL,
    description TEXT NULL,
    changes_json JSON NOT NULL,
    result_summary_json JSON NULL,
    scenario_status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_at DATETIME NOT NULL,
    accepted_at DATETIME NULL DEFAULT NULL,
    PRIMARY KEY (scenario_id),
    CONSTRAINT uk_scenarios_owner_id UNIQUE (student_id, scenario_id),
    CONSTRAINT uk_scenarios_accepted_schedule UNIQUE (accepted_schedule_id),
    KEY idx_scenarios_base_status (student_id, base_schedule_id, scenario_status),
    CONSTRAINT ck_scenarios_version CHECK (base_schedule_version >= 1),
    CONSTRAINT ck_scenarios_type CHECK (scenario_type IN ('MISSED_SESSION','REDUCED_AVAILABILITY','INCREASED_AVAILABILITY','DEADLINE_CHANGE','COMBINED')),
    CONSTRAINT ck_scenarios_status CHECK (scenario_status IN ('DRAFT','GENERATED','ACCEPTED','DISCARDED')),
    CONSTRAINT ck_scenarios_acceptance CHECK (
        (scenario_status = 'ACCEPTED' AND accepted_schedule_id IS NOT NULL AND accepted_schedule_id <> base_schedule_id AND accepted_at IS NOT NULL)
        OR (scenario_status <> 'ACCEPTED' AND accepted_schedule_id IS NULL AND accepted_at IS NULL)
    ),
    CONSTRAINT fk_scenarios_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_scenarios_base FOREIGN KEY (student_id, base_schedule_id) REFERENCES study_schedules(student_id, schedule_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_scenarios_accepted FOREIGN KEY (student_id, accepted_schedule_id) REFERENCES study_schedules(student_id, schedule_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS simulation_sessions (
    simulation_session_id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    scenario_id BIGINT NOT NULL,
    source_session_id BIGINT NULL DEFAULT NULL,
    topic_id BIGINT NULL DEFAULT NULL,
    task_id BIGINT NULL DEFAULT NULL,
    recovery_item_id BIGINT NULL DEFAULT NULL,
    proposed_start DATETIME NOT NULL,
    proposed_end DATETIME NOT NULL,
    change_reason TEXT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (simulation_session_id),
    KEY idx_sim_sessions_scenario_start (student_id, scenario_id, proposed_start),
    CONSTRAINT ck_sim_sessions_times CHECK (proposed_start < proposed_end),
    CONSTRAINT ck_sim_sessions_activity CHECK ((topic_id IS NOT NULL) + (task_id IS NOT NULL) + (recovery_item_id IS NOT NULL) = 1),
    CONSTRAINT fk_sim_sessions_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sim_sessions_scenario FOREIGN KEY (student_id, scenario_id) REFERENCES simulation_scenarios(student_id, scenario_id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_sim_sessions_source FOREIGN KEY (student_id, source_session_id) REFERENCES study_sessions(student_id, session_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sim_sessions_topic FOREIGN KEY (student_id, topic_id) REFERENCES topics(student_id, topic_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sim_sessions_task FOREIGN KEY (student_id, task_id) REFERENCES academic_tasks(student_id, task_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sim_sessions_recovery FOREIGN KEY (student_id, recovery_item_id) REFERENCES recovery_items(student_id, recovery_item_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Java services must enforce overlaps, one active schedule, status transitions,
-- authorization, prerequisite eligibility, source/base membership and version checks.
-- Topic deletion now also respects the new dependent activity references.
