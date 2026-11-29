-- V2: Explicit schema qualification, no automatic test execution.
-- DISPOSABLE TEST DATABASE ONLY. Create studyroute_schema_test_01 separately before importing.
-- This file contains a copy of the proposed schema, not a dump of live records.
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

CREATE TABLE IF NOT EXISTS `studyroute_schema_test_01`.`students` (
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

CREATE TABLE IF NOT EXISTS `studyroute_schema_test_01`.`subjects` (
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
        REFERENCES `studyroute_schema_test_01`.`students`(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `studyroute_schema_test_01`.`topics` (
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
        REFERENCES `studyroute_schema_test_01`.`students`(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_topics_subject FOREIGN KEY (student_id, subject_id)
        REFERENCES `studyroute_schema_test_01`.`subjects`(student_id, subject_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `studyroute_schema_test_01`.`topic_prerequisites` (
    student_id BIGINT NOT NULL,
    prerequisite_topic_id BIGINT NOT NULL,
    dependent_topic_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (student_id, prerequisite_topic_id, dependent_topic_id),
    KEY idx_prerequisites_dependent (student_id, dependent_topic_id),
    CONSTRAINT ck_prerequisites_no_self CHECK (prerequisite_topic_id <> dependent_topic_id),
    CONSTRAINT fk_prerequisites_student FOREIGN KEY (student_id)
        REFERENCES `studyroute_schema_test_01`.`students`(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_prerequisites_required FOREIGN KEY (student_id, prerequisite_topic_id)
        REFERENCES `studyroute_schema_test_01`.`topics`(student_id, topic_id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_prerequisites_dependent FOREIGN KEY (student_id, dependent_topic_id)
        REFERENCES `studyroute_schema_test_01`.`topics`(student_id, topic_id) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `studyroute_schema_test_01`.`topic_progress` (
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
        REFERENCES `studyroute_schema_test_01`.`students`(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_progress_topic FOREIGN KEY (student_id, topic_id)
        REFERENCES `studyroute_schema_test_01`.`topics`(student_id, topic_id) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Multi-edge cycles must be prevented by the Java service in a transaction
-- using a consistent student-level lock; SQL foreign keys do not enforce acyclicity.
-- Missing progress rows are treated as NOT_STARTED by the application.
-- No separate persisted learning-route table is required by the current draft.


-- Appu: academic tasks and recovery plans/items.
CREATE TABLE IF NOT EXISTS `studyroute_schema_test_01`.`academic_tasks` (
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
    CONSTRAINT fk_tasks_student FOREIGN KEY (student_id) REFERENCES `studyroute_schema_test_01`.`students`(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tasks_subject FOREIGN KEY (student_id, subject_id) REFERENCES `studyroute_schema_test_01`.`subjects`(student_id, subject_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tasks_topic FOREIGN KEY (student_id, subject_id, topic_id) REFERENCES `studyroute_schema_test_01`.`topics`(student_id, subject_id, topic_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `studyroute_schema_test_01`.`recovery_plans` (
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
    CONSTRAINT fk_recovery_plans_student FOREIGN KEY (student_id) REFERENCES `studyroute_schema_test_01`.`students`(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `studyroute_schema_test_01`.`recovery_items` (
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
    CONSTRAINT fk_recovery_items_student FOREIGN KEY (student_id) REFERENCES `studyroute_schema_test_01`.`students`(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_recovery_items_plan FOREIGN KEY (student_id, recovery_plan_id) REFERENCES `studyroute_schema_test_01`.`recovery_plans`(student_id, recovery_plan_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_recovery_items_topic FOREIGN KEY (student_id, topic_id) REFERENCES `studyroute_schema_test_01`.`topics`(student_id, topic_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Samarathunga: availability, scheduling and simulation.
CREATE TABLE IF NOT EXISTS `studyroute_schema_test_01`.`study_availability` (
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
    CONSTRAINT fk_availability_student FOREIGN KEY (student_id) REFERENCES `studyroute_schema_test_01`.`students`(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `studyroute_schema_test_01`.`study_schedules` (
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
    CONSTRAINT fk_schedules_student FOREIGN KEY (student_id) REFERENCES `studyroute_schema_test_01`.`students`(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `studyroute_schema_test_01`.`study_sessions` (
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
    CONSTRAINT fk_sessions_student FOREIGN KEY (student_id) REFERENCES `studyroute_schema_test_01`.`students`(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sessions_schedule FOREIGN KEY (student_id, schedule_id) REFERENCES `studyroute_schema_test_01`.`study_schedules`(student_id, schedule_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sessions_topic FOREIGN KEY (student_id, topic_id) REFERENCES `studyroute_schema_test_01`.`topics`(student_id, topic_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sessions_task FOREIGN KEY (student_id, task_id) REFERENCES `studyroute_schema_test_01`.`academic_tasks`(student_id, task_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sessions_recovery FOREIGN KEY (student_id, recovery_item_id) REFERENCES `studyroute_schema_test_01`.`recovery_items`(student_id, recovery_item_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `studyroute_schema_test_01`.`simulation_scenarios` (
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
    CONSTRAINT fk_scenarios_student FOREIGN KEY (student_id) REFERENCES `studyroute_schema_test_01`.`students`(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_scenarios_base FOREIGN KEY (student_id, base_schedule_id) REFERENCES `studyroute_schema_test_01`.`study_schedules`(student_id, schedule_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_scenarios_accepted FOREIGN KEY (student_id, accepted_schedule_id) REFERENCES `studyroute_schema_test_01`.`study_schedules`(student_id, schedule_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `studyroute_schema_test_01`.`simulation_sessions` (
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
    CONSTRAINT fk_sim_sessions_student FOREIGN KEY (student_id) REFERENCES `studyroute_schema_test_01`.`students`(student_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sim_sessions_scenario FOREIGN KEY (student_id, scenario_id) REFERENCES `studyroute_schema_test_01`.`simulation_scenarios`(student_id, scenario_id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_sim_sessions_source FOREIGN KEY (student_id, source_session_id) REFERENCES `studyroute_schema_test_01`.`study_sessions`(student_id, session_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sim_sessions_topic FOREIGN KEY (student_id, topic_id) REFERENCES `studyroute_schema_test_01`.`topics`(student_id, topic_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sim_sessions_task FOREIGN KEY (student_id, task_id) REFERENCES `studyroute_schema_test_01`.`academic_tasks`(student_id, task_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_sim_sessions_recovery FOREIGN KEY (student_id, recovery_item_id) REFERENCES `studyroute_schema_test_01`.`recovery_items`(student_id, recovery_item_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Java services must enforce overlaps, one active schedule, status transitions,
-- authorization, prerequisite eligibility, source/base membership and version checks.
-- Topic deletion now also respects the new dependent activity references.

DELIMITER $$
CREATE PROCEDURE `studyroute_schema_test_01`.`run_schema_integrity_tests_v2`()
BEGIN
    DECLARE midnight_minutes INT DEFAULT NULL;
    DECLARE err_01 INT DEFAULT 0;
    DECLARE err_02 INT DEFAULT 0;
    DECLARE err_03 INT DEFAULT 0;
    DECLARE err_04 INT DEFAULT 0;
    DECLARE err_05 INT DEFAULT 0;
    DECLARE err_06 INT DEFAULT 0;
    DECLARE err_07 INT DEFAULT 0;
    DECLARE err_08 INT DEFAULT 0;
    DECLARE err_09 INT DEFAULT 0;
    DECLARE err_10 INT DEFAULT 0;
    DECLARE err_11 INT DEFAULT 0;
    DECLARE err_12 INT DEFAULT 0;
    DECLARE err_13 INT DEFAULT 0;
    DECLARE err_14 INT DEFAULT 0;
    DECLARE err_15 INT DEFAULT 0;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;
    START TRANSACTION;

    INSERT INTO `studyroute_schema_test_01`.`students` (student_id, full_name, email, password_hash, created_at, updated_at) VALUES
      (1,'Fixture A','fixture-a@example.invalid','TEST_ONLY_NOT_A_PASSWORD', '2026-01-01 00:00:00','2026-01-01 00:00:00'),
      (2,'Fixture B','fixture-b@example.invalid','TEST_ONLY_NOT_A_PASSWORD', '2026-01-01 00:00:00','2026-01-01 00:00:00');
    INSERT INTO `studyroute_schema_test_01`.`subjects` (subject_id,student_id,subject_name,created_at,updated_at) VALUES
      (1,1,'Fixture subject A',UTC_TIMESTAMP(),UTC_TIMESTAMP()),(2,2,'Fixture subject B',UTC_TIMESTAMP(),UTC_TIMESTAMP());
    INSERT INTO `studyroute_schema_test_01`.`topics` (topic_id,student_id,subject_id,topic_name,estimated_minutes,created_at,updated_at) VALUES
      (1,1,1,'Foundation',60,UTC_TIMESTAMP(),UTC_TIMESTAMP()),(2,1,1,'Advanced',60,UTC_TIMESTAMP(),UTC_TIMESTAMP()),(3,2,2,'Other owner topic',60,UTC_TIMESTAMP(),UTC_TIMESTAMP());
    INSERT INTO `studyroute_schema_test_01`.`topic_prerequisites` (student_id,prerequisite_topic_id,dependent_topic_id,created_at) VALUES (1,1,2,UTC_TIMESTAMP());
    INSERT INTO `studyroute_schema_test_01`.`topic_progress` (student_id,topic_id,updated_at) VALUES (1,1,UTC_TIMESTAMP());
    INSERT INTO `studyroute_schema_test_01`.`academic_tasks` (task_id,student_id,subject_id,topic_id,title,task_type,estimated_minutes,created_at,updated_at) VALUES (1,1,1,1,'Valid task','STUDY',60,UTC_TIMESTAMP(),UTC_TIMESTAMP());
    INSERT INTO `studyroute_schema_test_01`.`recovery_plans` (recovery_plan_id,student_id,plan_title,generated_at,updated_at) VALUES (1,1,'Valid recovery plan',UTC_TIMESTAMP(),UTC_TIMESTAMP());
    INSERT INTO `studyroute_schema_test_01`.`recovery_items` (recovery_item_id,student_id,recovery_plan_id,topic_id,activity_title,recommendation,debt_reason,priority_key,estimated_minutes,created_at,updated_at) VALUES (1,1,1,1,'Review foundation','Review','Fixture',1,30,UTC_TIMESTAMP(),UTC_TIMESTAMP());
    INSERT INTO `studyroute_schema_test_01`.`study_availability` (availability_id,student_id,available_date,start_time,end_time,created_at,updated_at) VALUES (1,1,'2026-12-01','23:00:00','24:00:00',UTC_TIMESTAMP(),UTC_TIMESTAMP());
    INSERT INTO `studyroute_schema_test_01`.`study_schedules` (schedule_id,student_id,schedule_name,start_date,end_date,generated_at,updated_at) VALUES (1,1,'Valid schedule','2026-12-01','2026-12-07',UTC_TIMESTAMP(),UTC_TIMESTAMP());
    INSERT INTO `studyroute_schema_test_01`.`study_sessions` (session_id,student_id,schedule_id,topic_id,starts_at,ends_at,created_at,updated_at) VALUES (1,1,1,1,'2026-12-01 10:00:00','2026-12-01 11:00:00',UTC_TIMESTAMP(),UTC_TIMESTAMP());
    INSERT INTO `studyroute_schema_test_01`.`simulation_scenarios` (scenario_id,student_id,base_schedule_id,base_schedule_version,scenario_name,scenario_type,changes_json,created_at) VALUES (1,1,1,1,'Valid scenario','MISSED_SESSION','{}',UTC_TIMESTAMP());
    INSERT INTO `studyroute_schema_test_01`.`simulation_sessions` (simulation_session_id,student_id,scenario_id,source_session_id,topic_id,proposed_start,proposed_end,created_at) VALUES (1,1,1,1,1,'2026-12-01 12:00:00','2026-12-01 13:00:00',UTC_TIMESTAMP());
    SELECT TIME_TO_SEC(end_time) DIV 60 INTO midnight_minutes FROM `studyroute_schema_test_01`.`study_availability` WHERE availability_id=1;
    SAVEPOINT case_01;
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
            GET DIAGNOSTICS CONDITION 1 err_01 = MYSQL_ERRNO;
        UPDATE `studyroute_schema_test_01`.`students` SET email='fixture-a@example.invalid' WHERE student_id=2;
    END;
    ROLLBACK TO SAVEPOINT case_01;
    RELEASE SAVEPOINT case_01;
    SAVEPOINT case_02;
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
            GET DIAGNOSTICS CONDITION 1 err_02 = MYSQL_ERRNO;
        UPDATE `studyroute_schema_test_01`.`academic_tasks` SET topic_id=3 WHERE task_id=1;
    END;
    ROLLBACK TO SAVEPOINT case_02;
    RELEASE SAVEPOINT case_02;
    SAVEPOINT case_03;
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
            GET DIAGNOSTICS CONDITION 1 err_03 = MYSQL_ERRNO;
        UPDATE `studyroute_schema_test_01`.`academic_tasks` SET priority_level=6 WHERE task_id=1;
    END;
    ROLLBACK TO SAVEPOINT case_03;
    RELEASE SAVEPOINT case_03;
    SAVEPOINT case_04;
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
            GET DIAGNOSTICS CONDITION 1 err_04 = MYSQL_ERRNO;
        UPDATE `studyroute_schema_test_01`.`academic_tasks` SET task_type='ASSIGNMENT' WHERE task_id=1;
    END;
    ROLLBACK TO SAVEPOINT case_04;
    RELEASE SAVEPOINT case_04;
    SAVEPOINT case_05;
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
            GET DIAGNOSTICS CONDITION 1 err_05 = MYSQL_ERRNO;
        UPDATE `studyroute_schema_test_01`.`recovery_plans` SET plan_status='INVALID' WHERE recovery_plan_id=1;
    END;
    ROLLBACK TO SAVEPOINT case_05;
    RELEASE SAVEPOINT case_05;
    SAVEPOINT case_06;
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
            GET DIAGNOSTICS CONDITION 1 err_06 = MYSQL_ERRNO;
        UPDATE `studyroute_schema_test_01`.`recovery_items` SET estimated_minutes=0 WHERE recovery_item_id=1;
    END;
    ROLLBACK TO SAVEPOINT case_06;
    RELEASE SAVEPOINT case_06;
    SAVEPOINT case_07;
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
            GET DIAGNOSTICS CONDITION 1 err_07 = MYSQL_ERRNO;
        UPDATE `studyroute_schema_test_01`.`study_availability` SET start_time='24:00:00',end_time='23:00:00' WHERE availability_id=1;
    END;
    ROLLBACK TO SAVEPOINT case_07;
    RELEASE SAVEPOINT case_07;
    SAVEPOINT case_08;
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
            GET DIAGNOSTICS CONDITION 1 err_08 = MYSQL_ERRNO;
        UPDATE `studyroute_schema_test_01`.`study_schedules` SET end_date='2026-11-30' WHERE schedule_id=1;
    END;
    ROLLBACK TO SAVEPOINT case_08;
    RELEASE SAVEPOINT case_08;
    SAVEPOINT case_09;
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
            GET DIAGNOSTICS CONDITION 1 err_09 = MYSQL_ERRNO;
        UPDATE `studyroute_schema_test_01`.`study_sessions` SET task_id=1 WHERE session_id=1;
    END;
    ROLLBACK TO SAVEPOINT case_09;
    RELEASE SAVEPOINT case_09;
    SAVEPOINT case_10;
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
            GET DIAGNOSTICS CONDITION 1 err_10 = MYSQL_ERRNO;
        UPDATE `studyroute_schema_test_01`.`study_sessions` SET ends_at=starts_at WHERE session_id=1;
    END;
    ROLLBACK TO SAVEPOINT case_10;
    RELEASE SAVEPOINT case_10;
    SAVEPOINT case_11;
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
            GET DIAGNOSTICS CONDITION 1 err_11 = MYSQL_ERRNO;
        UPDATE `studyroute_schema_test_01`.`simulation_scenarios` SET changes_json='not-json' WHERE scenario_id=1;
    END;
    ROLLBACK TO SAVEPOINT case_11;
    RELEASE SAVEPOINT case_11;
    SAVEPOINT case_12;
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
            GET DIAGNOSTICS CONDITION 1 err_12 = MYSQL_ERRNO;
        UPDATE `studyroute_schema_test_01`.`simulation_scenarios` SET scenario_status='ACCEPTED' WHERE scenario_id=1;
    END;
    ROLLBACK TO SAVEPOINT case_12;
    RELEASE SAVEPOINT case_12;
    SAVEPOINT case_13;
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
            GET DIAGNOSTICS CONDITION 1 err_13 = MYSQL_ERRNO;
        UPDATE `studyroute_schema_test_01`.`simulation_sessions` SET topic_id=NULL WHERE simulation_session_id=1;
    END;
    ROLLBACK TO SAVEPOINT case_13;
    RELEASE SAVEPOINT case_13;
    SAVEPOINT case_14;
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
            GET DIAGNOSTICS CONDITION 1 err_14 = MYSQL_ERRNO;
        UPDATE `studyroute_schema_test_01`.`topic_prerequisites` SET dependent_topic_id=1 WHERE student_id=1 AND prerequisite_topic_id=1 AND dependent_topic_id=2;
    END;
    ROLLBACK TO SAVEPOINT case_14;
    RELEASE SAVEPOINT case_14;
    SAVEPOINT case_15;
    BEGIN
        DECLARE CONTINUE HANDLER FOR SQLEXCEPTION
            GET DIAGNOSTICS CONDITION 1 err_15 = MYSQL_ERRNO;
        UPDATE `studyroute_schema_test_01`.`topic_progress` SET confidence_level=101 WHERE student_id=1 AND topic_id=1;
    END;
    ROLLBACK TO SAVEPOINT case_15;
    RELEASE SAVEPOINT case_15;
    ROLLBACK;
    SELECT '01 Valid fixtures across all 13 tables' AS test_case, 'accepted' AS expected, 'accepted' AS observed, 'PASS' AS result
    UNION ALL SELECT '02 Midnight stored and read', '1440', CAST(midnight_minutes AS CHAR), IF(midnight_minutes=1440,'PASS','FAIL')
    UNION ALL SELECT '03 Duplicate email', '1062', CAST(err_01 AS CHAR), IF(err_01=1062,'PASS','FAIL')
    UNION ALL SELECT '04 Cross-student topic ownership', '1452', CAST(err_02 AS CHAR), IF(err_02=1452,'PASS','FAIL')
    UNION ALL SELECT '05 Invalid task priority', '4025', CAST(err_03 AS CHAR), IF(err_03=4025,'PASS','FAIL')
    UNION ALL SELECT '06 Assignment without deadline', '4025', CAST(err_04 AS CHAR), IF(err_04=4025,'PASS','FAIL')
    UNION ALL SELECT '07 Invalid recovery plan status', '4025', CAST(err_05 AS CHAR), IF(err_05=4025,'PASS','FAIL')
    UNION ALL SELECT '08 Invalid recovery duration', '4025', CAST(err_06 AS CHAR), IF(err_06=4025,'PASS','FAIL')
    UNION ALL SELECT '09 Availability reversed', '4025', CAST(err_07 AS CHAR), IF(err_07=4025,'PASS','FAIL')
    UNION ALL SELECT '10 Invalid schedule date range', '4025', CAST(err_08 AS CHAR), IF(err_08=4025,'PASS','FAIL')
    UNION ALL SELECT '11 Session with two activity references', '4025', CAST(err_09 AS CHAR), IF(err_09=4025,'PASS','FAIL')
    UNION ALL SELECT '12 Invalid session duration', '4025', CAST(err_10 AS CHAR), IF(err_10=4025,'PASS','FAIL')
    UNION ALL SELECT '13 Invalid scenario JSON', '4025', CAST(err_11 AS CHAR), IF(err_11=4025,'PASS','FAIL')
    UNION ALL SELECT '14 Accepted scenario without schedule', '4025', CAST(err_12 AS CHAR), IF(err_12=4025,'PASS','FAIL')
    UNION ALL SELECT '15 Simulation session without activity', '4025', CAST(err_13 AS CHAR), IF(err_13=4025,'PASS','FAIL')
    UNION ALL SELECT '16 Self prerequisite', '4025', CAST(err_14 AS CHAR), IF(err_14=4025,'PASS','FAIL')
    UNION ALL SELECT '17 Invalid confidence', '4025', CAST(err_15 AS CHAR), IF(err_15=4025,'PASS','FAIL')
    ;
END$$
DELIMITER ;
-- Installation only. Verify the database and routine location before calling.
-- No test procedure is called during import.
