# StudyRoute — Data Dictionary

> An Intelligent Study Planning and Learning Path Tool

## 1. Document Information

| Item              | Details                                         |
| ----------------- | ----------------------------------------------- |
| Project           | StudyRoute                                      |
| Institution       | National Institute of Business Management       |
| Programme         | Higher National Diploma in Software Engineering |
| Module            | Programming, Data Structures and Algorithms     |
| Development Phase | Phase 3 — Shared System Design                  |
| Document Version  | 1.0                                             |
| Document Status   | Draft for Team Review                           |
| Database          | MariaDB                                         |
| Database Name     | studyroute                                      |
| Storage Engine    | InnoDB                                          |
| Character Set     | utf8mb4                                         |
| Collation         | utf8mb4_unicode_ci                              |
| Number of Tables  | 13                                              |

---

## 2. Introduction

This data dictionary defines the proposed attributes,
data types, field lengths, constraints, default values
and validation requirements of the StudyRoute database.

It provides a standardized technical reference for all
developers and ensures consistency between the MariaDB
database, Java domain models, REST API contracts and
frontend implementations.

The document is derived from the approved project
proposal, system architecture, entity relationship
diagram and relational database schema.

---

## 3. Data Dictionary Notation

| Abbreviation | Meaning                                  |
| ------------ | ---------------------------------------- |
| PK           | Primary Key                              |
| FK           | Foreign Key                              |
| UK           | Unique Key                               |
| AI           | AUTO_INCREMENT                           |
| NN           | NOT NULL                                 |
| NULL         | Nullable attribute                       |
| CK           | Check Constraint                         |
| APP          | Value explicitly supplied by the backend |
| AUTO         | Automatically generated identifier       |

A default value of None means that no explicit database
default is defined.

All example values are fictional and are provided only
for documentation purposes.

---

## 4. General Data Standards

### 4.1 Identifier Standards

- Entity identifiers use signed BIGINT.
- Java identifier fields use Long or long.
- Primary identifiers are automatically generated.
- Foreign key types must match their referenced keys.
- Identifiers must remain stable.
- Student ownership must be validated.

### 4.2 Naming Standards

Database tables and columns use snake_case.

Java fields and variables use camelCase.

Java classes use PascalCase.

| Database Attribute | Java Attribute   |
| ------------------ | ---------------- |
| student_id         | studentId        |
| subject_name       | subjectName      |
| estimated_minutes  | estimatedMinutes |
| completion_status  | completionStatus |
| priority_key       | priorityKey      |

### 4.3 Timestamp Standards

Absolute timestamps are stored using DATETIME with
a consistent UTC convention.

The Java backend is responsible for supplying UTC
timestamps and converting them to the student's timezone
when displaying information.

Creation timestamps are assigned when records are created.

Update timestamps are refreshed when records are modified.

The initial default student timezone is Asia/Colombo.

### 4.4 Text Standards

- Leading and trailing whitespace should be removed.
- Required text fields must not contain empty strings.
- Text lengths must be validated before database insertion.
- Student email addresses must be normalized consistently.
- Passwords must never be stored in plain text.

### 4.5 Duration Standards

All estimated study durations are stored as whole minutes.

Examples:

| Duration              | Stored Value |
| --------------------- | ------------ |
| 15 minutes            | 15           |
| 30 minutes            | 30           |
| 1 hour                | 60           |
| 1 hour and 30 minutes | 90           |
| 2 hours               | 120          |

Estimated durations must be greater than zero.

---

## 5. Table 01 — Students

### Table Information

| Item       | Details                                        |
| ---------- | ---------------------------------------------- |
| Table Name | students                                       |
| Entity ID  | E01                                            |
| Ownership  | Shared                                         |
| Purpose    | Store student accounts and profile information |

### Attributes

| Attribute     | Data Type    | Null | Default      | Key / Constraint | Description                 |
| ------------- | ------------ | ---- | ------------ | ---------------- | --------------------------- |
| student_id    | BIGINT       | No   | AUTO         | PK, AI           | Unique student identifier   |
| full_name     | VARCHAR(150) | No   | None         | NN               | Student full name           |
| email         | VARCHAR(254) | No   | None         | UK               | Unique email address        |
| password_hash | VARCHAR(255) | No   | None         | NN               | Secure password hash        |
| timezone      | VARCHAR(100) | No   | Asia/Colombo | NN               | IANA timezone identifier    |
| created_at    | DATETIME     | No   | APP          | NN               | Account creation timestamp  |
| updated_at    | DATETIME     | No   | APP          | NN               | Last modification timestamp |

### Example Values

| Attribute     | Example                      |
| ------------- | ---------------------------- |
| student_id    | 1                            |
| full_name     | Demo Student                 |
| email         | student@example.com          |
| password_hash | Secure encoded password hash |
| timezone      | Asia/Colombo                 |
| created_at    | 2026-11-28 03:30:00          |
| updated_at    | 2026-11-28 03:30:00          |

### Validation Rules

- Full name must not be empty.
- Email must follow a valid email format.
- Duplicate email addresses are prohibited.
- Password hashes must use the agreed secure hashing mechanism.
- Timezone must be a valid supported IANA timezone identifier.
- Password hashes must never appear in public API responses.

---

## 6. Table 02 — Subjects

### Table Information

| Item                  | Details                  |
| --------------------- | ------------------------ |
| Table Name            | subjects                 |
| Entity ID             | E02                      |
| Responsible Developer | Methmal                  |
| Feature               | Learning Route Generator |
| Purpose               | Store academic subjects  |

### Attributes

| Attribute    | Data Type    | Null | Default | Key / Constraint | Description               |
| ------------ | ------------ | ---- | ------- | ---------------- | ------------------------- |
| subject_id   | BIGINT       | No   | AUTO    | PK, AI           | Unique subject identifier |
| student_id   | BIGINT       | No   | None    | FK               | Owner of the subject      |
| subject_name | VARCHAR(150) | No   | None    | NN               | Academic subject name     |
| description  | TEXT         | Yes  | NULL    | Optional         | Subject description       |
| created_at   | DATETIME     | No   | APP     | NN               | Creation timestamp        |
| updated_at   | DATETIME     | No   | APP     | NN               | Modification timestamp    |

### Example Values

| Attribute    | Example                       |
| ------------ | ----------------------------- |
| subject_id   | 101                           |
| student_id   | 1                             |
| subject_name | Programming                   |
| description  | Java programming fundamentals |

### Foreign Keys

- student_id references students.student_id.

### Unique Keys

- student_id, subject_id
- student_id, subject_name

### Validation Rules

- A subject must belong to an existing student.
- Subject name must not be empty.
- Duplicate subject names for the same student are prohibited.
- Students must not access subjects owned by other students.

---

## 7. Table 03 — Topics

### Table Information

| Item                  | Details                          |
| --------------------- | -------------------------------- |
| Table Name            | topics                           |
| Entity ID             | E03                              |
| Responsible Developer | Methmal                          |
| Feature               | Learning Route Generator         |
| Purpose               | Store individual learning topics |

### Attributes

| Attribute         | Data Type    | Null | Default | Key / Constraint | Description              |
| ----------------- | ------------ | ---- | ------- | ---------------- | ------------------------ |
| topic_id          | BIGINT       | No   | AUTO    | PK, AI           | Unique topic identifier  |
| student_id        | BIGINT       | No   | None    | FK               | Topic owner              |
| subject_id        | BIGINT       | No   | None    | FK               | Associated subject       |
| topic_name        | VARCHAR(150) | No   | None    | NN               | Learning topic name      |
| description       | TEXT         | Yes  | NULL    | Optional         | Topic description        |
| estimated_minutes | INT          | No   | None    | CK               | Estimated study duration |
| created_at        | DATETIME     | No   | APP     | NN               | Creation timestamp       |
| updated_at        | DATETIME     | No   | APP     | NN               | Modification timestamp   |

### Example Values

| Attribute         | Example                         |
| ----------------- | ------------------------------- |
| topic_id          | 1001                            |
| student_id        | 1                               |
| subject_id        | 101                             |
| topic_name        | Java Fundamentals               |
| description       | Variables and basic Java syntax |
| estimated_minutes | 120                             |

### Foreign Keys

- student_id references students.student_id.
- student_id, subject_id reference subjects.

### Unique Keys

- student_id, topic_id
- student_id, subject_id, topic_id
- student_id, subject_id, topic_name

### Validation Rules

- A topic must belong to an existing subject.
- Topic and subject must belong to the same student.
- Estimated duration must be greater than zero.
- Duplicate topic names within the same subject are prohibited.

### Algorithm Integration

Each topic represents a vertex in the directed graph.

---

## 8. Table 04 — Topic Prerequisites

### Table Information

| Item                  | Details                                   |
| --------------------- | ----------------------------------------- |
| Table Name            | topic_prerequisites                       |
| Entity ID             | E04                                       |
| Responsible Developer | Methmal                                   |
| Feature               | Learning Route Generator                  |
| Purpose               | Store directed prerequisite relationships |

### Attributes

| Attribute             | Data Type | Null | Default | Key / Constraint | Description                     |
| --------------------- | --------- | ---- | ------- | ---------------- | ------------------------------- |
| student_id            | BIGINT    | No   | None    | PK, FK           | Relationship owner              |
| prerequisite_topic_id | BIGINT    | No   | None    | PK, FK           | Required preceding topic        |
| dependent_topic_id    | BIGINT    | No   | None    | PK, FK           | Topic depending on prerequisite |
| created_at            | DATETIME  | No   | APP     | NN               | Relationship creation timestamp |

### Composite Primary Key

- student_id
- prerequisite_topic_id
- dependent_topic_id

### Foreign Keys

- student_id references students.student_id.
- student_id, prerequisite_topic_id reference topics.
- student_id, dependent_topic_id reference topics.

### Example Records

| student_id | prerequisite_topic_id | dependent_topic_id |
| ---------- | --------------------- | ------------------ |
| 1          | 1001                  | 1002               |
| 1          | 1001                  | 1003               |
| 1          | 1002                  | 1004               |
| 1          | 1003                  | 1004               |

### Validation Rules

- Both referenced topics must exist.
- Both topics must belong to the same student.
- Self-referencing prerequisites are prohibited.
- Duplicate prerequisite relationships are prohibited.
- Circular prerequisite relationships are prohibited.
- Cross-subject prerequisites are allowed within the same student's data.

### Algorithm Integration

Each record represents a directed edge:

```text
prerequisite_topic_id -> dependent_topic_id
```

Example adjacency list:

```text
1001 -> [1002, 1003]
1002 -> [1004]
1003 -> [1004]
1004 -> []
```

Cycle detection and topological sorting must be
implemented in Java.

The database alone cannot detect all circular
prerequisite relationships.

---

## 9. Table 05 — Topic Progress

### Table Information

| Item       | Details                                              |
| ---------- | ---------------------------------------------------- |
| Table Name | topic_progress                                       |
| Entity ID  | E05                                                  |
| Ownership  | Shared                                               |
| Purpose    | Store learning completion and confidence information |

### Attributes

| Attribute         | Data Type        | Null | Default     | Key / Constraint | Description                |
| ----------------- | ---------------- | ---- | ----------- | ---------------- | -------------------------- |
| student_id        | BIGINT           | No   | None        | PK, FK           | Progress owner             |
| topic_id          | BIGINT           | No   | None        | PK, FK           | Associated topic           |
| completion_status | VARCHAR(30)      | No   | NOT_STARTED | CK               | Current learning status    |
| confidence_level  | TINYINT UNSIGNED | Yes  | NULL        | CK               | Self-assessed confidence   |
| completed_at      | DATETIME         | Yes  | NULL        | Optional         | Topic completion timestamp |
| updated_at        | DATETIME         | No   | APP         | NN               | Last progress update       |

### Composite Primary Key

- student_id
- topic_id

### Foreign Keys

- student_id references students.student_id.
- student_id, topic_id reference topics.

### Completion Status Values

| Value       | Meaning                                   |
| ----------- | ----------------------------------------- |
| NOT_STARTED | Learning has not started                  |
| IN_PROGRESS | Learning is ongoing                       |
| COMPLETED   | Student has marked the topic as completed |

### Proposed Confidence Scale

| Confidence Level | Interpretation          |
| ---------------- | ----------------------- |
| 0–39             | Very low confidence     |
| 40–59            | Low confidence          |
| 60–79            | Moderate confidence     |
| 80–100           | High confidence         |
| NULL             | Confidence not assessed |

These thresholds are proposed design values and
must be confirmed during learning debt algorithm design.

### Example Values

| Attribute         | Example             |
| ----------------- | ------------------- |
| student_id        | 1                   |
| topic_id          | 1001                |
| completion_status | COMPLETED           |
| confidence_level  | 85                  |
| completed_at      | 2026-11-28 08:30:00 |

### Validation Rules

- Confidence must be between 0 and 100 when provided.
- Missing progress records are treated as NOT_STARTED.
- Missing confidence values must remain unknown.
- Unknown confidence must not automatically be interpreted as zero.
- Completion timestamps must be recorded when a topic is marked completed.
- Reopening a topic clears its current completion timestamp.

### Feature Integration

Learning Route Generator:

- Identifies completed prerequisites.
- Identifies remaining learning topics.

Learning Debt Detector:

- Identifies incomplete foundational topics.
- Evaluates self-assessed confidence.

What-If Simulator:

- Excludes completed activities where appropriate.
- Recalculates schedules using current progress.

---

## 10. Table 06 — Academic Tasks

### Table Information

| Item                  | Details                                     |
| --------------------- | ------------------------------------------- |
| Table Name            | academic_tasks                              |
| Entity ID             | E06                                         |
| Responsible Developer | Appu                                        |
| Feature               | Learning Debt Detector and Recovery Planner |
| Purpose               | Store academic activities and deadlines     |

### Attributes

| Attribute         | Data Type        | Null | Default | Key / Constraint | Description                   |
| ----------------- | ---------------- | ---- | ------- | ---------------- | ----------------------------- |
| task_id           | BIGINT           | No   | AUTO    | PK, AI           | Unique task identifier        |
| student_id        | BIGINT           | No   | None    | FK               | Task owner                    |
| subject_id        | BIGINT           | No   | None    | FK               | Associated subject            |
| topic_id          | BIGINT           | Yes  | NULL    | FK               | Optional associated topic     |
| title             | VARCHAR(200)     | No   | None    | NN               | Academic task title           |
| description       | TEXT             | Yes  | NULL    | Optional         | Task description              |
| task_type         | VARCHAR(30)      | No   | None    | CK               | Category of academic activity |
| deadline          | DATETIME         | Yes  | NULL    | Conditional      | Academic deadline             |
| priority_level    | TINYINT UNSIGNED | No   | 3       | CK               | User-defined priority         |
| estimated_minutes | INT              | No   | None    | CK               | Estimated completion duration |
| task_status       | VARCHAR(30)      | No   | PENDING | CK               | Current task status           |
| completed_at      | DATETIME         | Yes  | NULL    | Optional         | Completion timestamp          |
| created_at        | DATETIME         | No   | APP     | NN               | Creation timestamp            |
| updated_at        | DATETIME         | No   | APP     | NN               | Modification timestamp        |

### Foreign Keys

- student_id references students.
- student_id, subject_id reference subjects.
- student_id, subject_id, topic_id reference topics.

### Unique Keys

- student_id, task_id

### Task Types

| Value       | Meaning                          |
| ----------- | -------------------------------- |
| ASSIGNMENT  | Academic assignment              |
| EXAMINATION | Examination preparation activity |
| STUDY       | General study activity           |
| REVISION    | Revision activity                |
| OTHER       | Other academic activity          |

### Task Status Values

- PENDING
- IN_PROGRESS
- COMPLETED
- CANCELLED

### Priority Levels

| Value | Priority |
| ----- | -------- |
| 1     | Critical |
| 2     | High     |
| 3     | Medium   |
| 4     | Low      |
| 5     | Very Low |

### Example Values

| Attribute         | Example             |
| ----------------- | ------------------- |
| task_id           | 2001                |
| student_id        | 1                   |
| subject_id        | 101                 |
| topic_id          | 1004                |
| title             | Arrays Assignment   |
| task_type         | ASSIGNMENT          |
| deadline          | 2026-12-05 12:30:00 |
| priority_level    | 2                   |
| estimated_minutes | 90                  |
| task_status       | PENDING             |

### Validation Rules

- Estimated duration must be greater than zero.
- Priority level must be between 1 and 5.
- Assignments and examinations require deadlines.
- Other task types may have optional deadlines.
- Related subject and topic must belong to the same student.
- An associated topic must belong to the selected subject.
- Overdue tasks must be identified rather than automatically deleted.

### Algorithm Integration

Task priority and deadline urgency provide inputs
for the min-heap prioritization algorithm.

User-defined priority is not necessarily identical
to the final calculated heap priority key.

---

## 11. Table 07 — Recovery Plans

### Table Information

| Item                  | Details                                     |
| --------------------- | ------------------------------------------- |
| Table Name            | recovery_plans                              |
| Entity ID             | E07                                         |
| Responsible Developer | Appu                                        |
| Feature               | Learning Debt Detector and Recovery Planner |
| Purpose               | Store generated recovery plans              |

### Attributes

| Attribute        | Data Type    | Null | Default | Key / Constraint | Description                     |
| ---------------- | ------------ | ---- | ------- | ---------------- | ------------------------------- |
| recovery_plan_id | BIGINT       | No   | AUTO    | PK, AI           | Unique recovery plan identifier |
| student_id       | BIGINT       | No   | None    | FK               | Recovery plan owner             |
| plan_title       | VARCHAR(200) | No   | None    | NN               | Recovery plan title             |
| plan_status      | VARCHAR(30)  | No   | DRAFT   | CK               | Current plan status             |
| generated_at     | DATETIME     | No   | APP     | NN               | Plan generation timestamp       |
| updated_at       | DATETIME     | No   | APP     | NN               | Modification timestamp          |

### Foreign Keys

- student_id references students.

### Unique Keys

- student_id, recovery_plan_id

### Plan Status Values

| Value     | Meaning                                |
| --------- | -------------------------------------- |
| DRAFT     | Generated but not activated            |
| ACTIVE    | Currently being followed               |
| COMPLETED | Required recovery activities completed |
| ARCHIVED  | Retained for historical reference      |

### Example Values

| Attribute        | Example                         |
| ---------------- | ------------------------------- |
| recovery_plan_id | 3001                            |
| student_id       | 1                               |
| plan_title       | Programming Foundation Recovery |
| plan_status      | ACTIVE                          |

### Validation Rules

- A recovery plan must belong to an existing student.
- Plan title must not be empty.
- Completed plans must satisfy agreed completion rules.
- Archived plans must be protected from normal editing.

---

## 12. Table 08 — Recovery Items

### Table Information

| Item                  | Details                                           |
| --------------------- | ------------------------------------------------- |
| Table Name            | recovery_items                                    |
| Entity ID             | E08                                               |
| Responsible Developer | Appu                                              |
| Feature               | Learning Debt Detector and Recovery Planner       |
| Purpose               | Store individual revision and recovery activities |

### Attributes

| Attribute         | Data Type    | Null | Default | Key / Constraint | Description                         |
| ----------------- | ------------ | ---- | ------- | ---------------- | ----------------------------------- |
| recovery_item_id  | BIGINT       | No   | AUTO    | PK, AI           | Unique recovery activity identifier |
| student_id        | BIGINT       | No   | None    | FK               | Activity owner                      |
| recovery_plan_id  | BIGINT       | No   | None    | FK               | Associated recovery plan            |
| topic_id          | BIGINT       | No   | None    | FK               | Topic requiring recovery            |
| activity_title    | VARCHAR(200) | No   | None    | NN               | Recovery activity title             |
| recommendation    | TEXT         | No   | None    | NN               | Suggested revision activity         |
| debt_reason       | TEXT         | No   | None    | NN               | Explanation of identified debt      |
| priority_key      | INT          | No   | None    | APP              | Calculated priority key             |
| estimated_minutes | INT          | No   | None    | CK               | Estimated recovery duration         |
| recovery_status   | VARCHAR(30)  | No   | PENDING | CK               | Current recovery status             |
| completed_at      | DATETIME     | Yes  | NULL    | Optional         | Completion timestamp                |
| created_at        | DATETIME     | No   | APP     | NN               | Creation timestamp                  |
| updated_at        | DATETIME     | No   | APP     | NN               | Modification timestamp              |

### Foreign Keys

- student_id references students.
- student_id, recovery_plan_id reference recovery_plans.
- student_id, topic_id reference topics.

### Unique Keys

- student_id, recovery_item_id

### Recovery Status Values

- PENDING
- IN_PROGRESS
- COMPLETED
- CANCELLED

### Example Values

| Attribute         | Example                                    |
| ----------------- | ------------------------------------------ |
| recovery_item_id  | 4001                                       |
| student_id        | 1                                          |
| recovery_plan_id  | 3001                                       |
| topic_id          | 1001                                       |
| activity_title    | Revise Java Fundamentals                   |
| recommendation    | Review variables and practice basic syntax |
| debt_reason       | Incomplete prerequisite for Arrays         |
| priority_key      | 5                                          |
| estimated_minutes | 45                                         |
| recovery_status   | PENDING                                    |

### Validation Rules

- Recovery items must belong to valid recovery plans.
- Related records must belong to the same student.
- Estimated duration must be positive.
- Priority keys must be calculated by the backend.
- Smaller priority keys represent higher priorities.
- Mandatory prerequisite constraints must be respected.

### Algorithm Integration

Recovery activities are inserted into the custom
Java binary min-heap.

Example:

```text
Priority 5  -> Java Fundamentals
Priority 10 -> Conditional Statements
Priority 15 -> Loops
Priority 20 -> Arrays
```

Equal priority keys should use an agreed deterministic
tie-breaking rule.

The final priority calculation formula and key range
will be defined during algorithm design.

---

## 13. Table 09 — Study Availability

### Table Information

| Item                  | Details                                     |
| --------------------- | ------------------------------------------- |
| Table Name            | study_availability                          |
| Entity ID             | E09                                         |
| Responsible Developer | Samarathunga                                |
| Feature               | What-If Study Route Simulator               |
| Purpose               | Store available and preferred study periods |

### Attributes

| Attribute       | Data Type | Null | Default | Key / Constraint | Description                      |
| --------------- | --------- | ---- | ------- | ---------------- | -------------------------------- |
| availability_id | BIGINT    | No   | AUTO    | PK, AI           | Unique availability identifier   |
| student_id      | BIGINT    | No   | None    | FK               | Availability owner               |
| available_date  | DATE      | No   | None    | NN               | Local study date                 |
| start_time      | TIME      | No   | None    | CK               | Local beginning time             |
| end_time        | TIME      | No   | None    | CK               | Local ending time                |
| is_preferred    | BOOLEAN   | No   | FALSE   | CK               | Preferred study period indicator |
| created_at      | DATETIME  | No   | APP     | NN               | Creation timestamp               |
| updated_at      | DATETIME  | No   | APP     | NN               | Modification timestamp           |

### Foreign Keys

- student_id references students.

### Unique Keys

- student_id, available_date, start_time, end_time

### Example Values

| Attribute       | Example    |
| --------------- | ---------- |
| availability_id | 5001       |
| student_id      | 1          |
| available_date  | 2026-11-30 |
| start_time      | 18:00:00   |
| end_time        | 20:00:00   |
| is_preferred    | TRUE       |

### Calculated Availability

```text
Available minutes = Ending time - Starting time

18:00 to 20:00 = 120 minutes
```

Available minutes are calculated rather than stored
as an additional database attribute.

### Validation Rules

- Start time must be earlier than end time.
- Availability periods must not overlap.
- Multiple non-overlapping periods per day are allowed.
- Adjacent periods are permitted.
- Preferred periods receive scheduling preference.
- Availability periods use the student's local timezone.

### Midnight Convention

Availability intervals are treated as half-open
intervals: start inclusive, end exclusive.

A proposed end-of-day boundary is 24:00:00.

Intervals crossing midnight are divided into two
daily availability records.

Because Java LocalTime cannot represent 24:00,
the backend must handle this boundary explicitly,
for example using minutes from the beginning of
the day or a dedicated time-boundary value object.

MariaDB and JDBC compatibility must be verified
before finalizing this convention.

---

## 14. Table 10 — Study Schedules

### Table Information

| Item                  | Details                                  |
| --------------------- | ---------------------------------------- |
| Table Name            | study_schedules                          |
| Entity ID             | E10                                      |
| Responsible Developer | Samarathunga                             |
| Feature               | What-If Study Route Simulator            |
| Purpose               | Store generated and accepted study plans |

### Attributes

| Attribute       | Data Type    | Null | Default | Key / Constraint | Description                |
| --------------- | ------------ | ---- | ------- | ---------------- | -------------------------- |
| schedule_id     | BIGINT       | No   | AUTO    | PK, AI           | Unique schedule identifier |
| student_id      | BIGINT       | No   | None    | FK               | Schedule owner             |
| schedule_name   | VARCHAR(200) | No   | None    | NN               | Schedule name              |
| start_date      | DATE         | No   | None    | CK               | First schedule date        |
| end_date        | DATE         | No   | None    | CK               | Last schedule date         |
| schedule_status | VARCHAR(30)  | No   | DRAFT   | CK               | Current schedule status    |
| version         | INT          | No   | 1       | CK               | Schedule revision version  |
| generated_at    | DATETIME     | No   | APP     | NN               | Generation timestamp       |
| updated_at      | DATETIME     | No   | APP     | NN               | Modification timestamp     |

### Foreign Keys

- student_id references students.

### Unique Keys

- student_id, schedule_id

### Schedule Status Values

| Value    | Meaning                  |
| -------- | ------------------------ |
| DRAFT    | Generated but not active |
| ACTIVE   | Current study schedule   |
| ARCHIVED | Historical schedule      |

### Example Values

| Attribute       | Example           |
| --------------- | ----------------- |
| schedule_id     | 6001              |
| student_id      | 1                 |
| schedule_name   | Week 1 Study Plan |
| start_date      | 2026-11-30        |
| end_date        | 2026-12-06        |
| schedule_status | ACTIVE            |
| version         | 1                 |

### Validation Rules

- End date must not precede start date.
- Schedule version must be at least 1.
- Only one active schedule per student is permitted.
- Schedule versions must increase when relevant changes occur.
- Archived schedules must remain protected from normal editing.
- Schedule dates are inclusive calendar dates.

A daily schedule may use the same start and end date.

Weekly schedules may cover seven calendar dates.

---

## 15. Table 11 — Study Sessions

### Table Information

| Item                  | Details                                        |
| --------------------- | ---------------------------------------------- |
| Table Name            | study_sessions                                 |
| Entity ID             | E11                                            |
| Responsible Developer | Samarathunga                                   |
| Feature               | What-If Study Route Simulator                  |
| Purpose               | Store individual scheduled academic activities |

### Attributes

| Attribute        | Data Type   | Null | Default | Key / Constraint | Description                 |
| ---------------- | ----------- | ---- | ------- | ---------------- | --------------------------- |
| session_id       | BIGINT      | No   | AUTO    | PK, AI           | Unique session identifier   |
| student_id       | BIGINT      | No   | None    | FK               | Session owner               |
| schedule_id      | BIGINT      | No   | None    | FK               | Associated study schedule   |
| topic_id         | BIGINT      | Yes  | NULL    | FK               | Scheduled learning topic    |
| task_id          | BIGINT      | Yes  | NULL    | FK               | Scheduled academic task     |
| recovery_item_id | BIGINT      | Yes  | NULL    | FK               | Scheduled recovery activity |
| starts_at        | DATETIME    | No   | None    | CK               | Session starting timestamp  |
| ends_at          | DATETIME    | No   | None    | CK               | Session ending timestamp    |
| session_status   | VARCHAR(30) | No   | PLANNED | CK               | Current session status      |
| completed_at     | DATETIME    | Yes  | NULL    | Optional         | Actual completion timestamp |
| created_at       | DATETIME    | No   | APP     | NN               | Creation timestamp          |
| updated_at       | DATETIME    | No   | APP     | NN               | Modification timestamp      |

### Foreign Keys

- student_id references students.
- student_id, schedule_id reference study_schedules.
- student_id, topic_id reference topics.
- student_id, task_id reference academic_tasks.
- student_id, recovery_item_id reference recovery_items.

### Unique Keys

- student_id, session_id

### Session Status Values

| Value     | Meaning                    |
| --------- | -------------------------- |
| PLANNED   | Scheduled for completion   |
| COMPLETED | Session completed          |
| MISSED    | Planned session was missed |
| CANCELLED | Session cancelled          |

### Activity Reference Constraint

Exactly one of the following attributes must contain
a non-null value:

- topic_id
- task_id
- recovery_item_id

### Example Values

| Attribute        | Example             |
| ---------------- | ------------------- |
| session_id       | 7001                |
| student_id       | 1                   |
| schedule_id      | 6001                |
| topic_id         | 1001                |
| task_id          | NULL                |
| recovery_item_id | NULL                |
| starts_at        | 2026-11-30 12:30:00 |
| ends_at          | 2026-11-30 14:30:00 |
| session_status   | PLANNED             |

The example timestamps are UTC and correspond
to 18:00–20:00 in Asia/Colombo.

### Validation Rules

- Ending timestamp must follow starting timestamp.
- Exactly one activity reference is required.
- Related records must belong to the same student.
- Planned sessions must not overlap.
- Sessions must remain within the schedule date range.
- Sessions must respect available study periods.
- Applicable topic prerequisites must be respected.
- Task deadlines must be considered.

Completing a session does not automatically mean
that the complete learning topic has been mastered.

Topic completion is maintained independently
through topic_progress.

---

## 16. Table 12 — Simulation Scenarios

### Table Information

| Item                  | Details                                     |
| --------------------- | ------------------------------------------- |
| Table Name            | simulation_scenarios                        |
| Entity ID             | E12                                         |
| Responsible Developer | Samarathunga                                |
| Feature               | What-If Study Route Simulator               |
| Purpose               | Store hypothetical study planning scenarios |

### Attributes

| Attribute             | Data Type    | Null | Default | Key / Constraint | Description                   |
| --------------------- | ------------ | ---- | ------- | ---------------- | ----------------------------- |
| scenario_id           | BIGINT       | No   | AUTO    | PK, AI           | Unique scenario identifier    |
| student_id            | BIGINT       | No   | None    | FK               | Scenario owner                |
| base_schedule_id      | BIGINT       | No   | None    | FK               | Original study schedule       |
| accepted_schedule_id  | BIGINT       | Yes  | NULL    | FK, UK           | Revised accepted schedule     |
| base_schedule_version | INT          | No   | None    | CK               | Original schedule version     |
| scenario_name         | VARCHAR(200) | No   | None    | NN               | Scenario title                |
| scenario_type         | VARCHAR(30)  | No   | None    | CK               | Hypothetical change category  |
| description           | TEXT         | Yes  | NULL    | Optional         | Scenario description          |
| changes_json          | JSON         | No   | APP     | NN               | Hypothetical input changes    |
| result_summary_json   | JSON         | Yes  | NULL    | Optional         | Results and warnings          |
| scenario_status       | VARCHAR(30)  | No   | DRAFT   | CK               | Current scenario status       |
| created_at            | DATETIME     | No   | APP     | NN               | Scenario creation timestamp   |
| accepted_at           | DATETIME     | Yes  | NULL    | Optional         | Scenario acceptance timestamp |

### Foreign Keys

- student_id references students.
- student_id, base_schedule_id reference study_schedules.
- student_id, accepted_schedule_id reference study_schedules.

### Unique Keys

- student_id, scenario_id
- accepted_schedule_id

### Scenario Types

| Value                  | Meaning                           |
| ---------------------- | --------------------------------- |
| MISSED_SESSION         | One or more study sessions missed |
| REDUCED_AVAILABILITY   | Available study time reduced      |
| INCREASED_AVAILABILITY | Available study time increased    |
| DEADLINE_CHANGE        | Academic deadline changed         |
| COMBINED               | Multiple hypothetical changes     |

### Scenario Status Values

| Value     | Meaning                        |
| --------- | ------------------------------ |
| DRAFT     | Scenario created               |
| GENERATED | Alternative schedule generated |
| ACCEPTED  | Revised schedule accepted      |
| DISCARDED | Scenario rejected              |

### Example Values

| Attribute             | Example                     |
| --------------------- | --------------------------- |
| scenario_id           | 8001                        |
| student_id            | 1                           |
| base_schedule_id      | 6001                        |
| accepted_schedule_id  | NULL                        |
| base_schedule_version | 1                           |
| scenario_name         | Missed Monday Study Session |
| scenario_type         | MISSED_SESSION              |
| scenario_status       | GENERATED                   |

### Illustrative changes_json

```json
{
  "missedSessionIds": [7001]
}
```

### Illustrative result_summary_json

```json
{
  "rescheduledSessions": 1,
  "unscheduledActivities": 0,
  "deadlineConflicts": 0,
  "warnings": []
}
```

These JSON examples are preliminary.

Their final structures will be defined in
the REST API and simulation algorithm contracts.

### Validation Rules

- Base schedule must exist.
- Base schedule must belong to the same student.
- Base schedule version must be positive.
- Original schedules must remain unchanged during simulation.
- Only generated scenarios can be accepted.
- Acceptance requires current academic data revalidation.
- Accepted scenarios must reference a revised schedule.
- Accepted schedule must differ from the base schedule.
- Non-accepted scenarios must not have an accepted schedule identifier.
- Non-accepted scenarios must not have an acceptance timestamp.
- Scenario acceptance must be transactional.

---

## 17. Table 13 — Simulation Sessions

### Table Information

| Item                  | Details                                    |
| --------------------- | ------------------------------------------ |
| Table Name            | simulation_sessions                        |
| Entity ID             | E13                                        |
| Responsible Developer | Samarathunga                               |
| Feature               | What-If Study Route Simulator              |
| Purpose               | Store alternative simulated study sessions |

### Attributes

| Attribute             | Data Type | Null | Default | Key / Constraint | Description                         |
| --------------------- | --------- | ---- | ------- | ---------------- | ----------------------------------- |
| simulation_session_id | BIGINT    | No   | AUTO    | PK, AI           | Unique simulated session identifier |
| student_id            | BIGINT    | No   | None    | FK               | Session owner                       |
| scenario_id           | BIGINT    | No   | None    | FK               | Associated simulation               |
| source_session_id     | BIGINT    | Yes  | NULL    | FK               | Original study session              |
| topic_id              | BIGINT    | Yes  | NULL    | FK               | Associated learning topic           |
| task_id               | BIGINT    | Yes  | NULL    | FK               | Associated academic task            |
| recovery_item_id      | BIGINT    | Yes  | NULL    | FK               | Associated recovery activity        |
| proposed_start        | DATETIME  | No   | None    | CK               | Proposed starting timestamp         |
| proposed_end          | DATETIME  | No   | None    | CK               | Proposed ending timestamp           |
| change_reason         | TEXT      | Yes  | NULL    | Optional         | Explanation of schedule change      |
| created_at            | DATETIME  | No   | APP     | NN               | Creation timestamp                  |

### Foreign Keys

- student_id references students.
- student_id, scenario_id reference simulation_scenarios.
- student_id, source_session_id reference study_sessions.
- student_id, topic_id reference topics.
- student_id, task_id reference academic_tasks.
- student_id, recovery_item_id reference recovery_items.

### Example Values

| Attribute             | Example                           |
| --------------------- | --------------------------------- |
| simulation_session_id | 9001                              |
| student_id            | 1                                 |
| scenario_id           | 8001                              |
| source_session_id     | 7001                              |
| topic_id              | 1001                              |
| task_id               | NULL                              |
| recovery_item_id      | NULL                              |
| proposed_start        | 2026-12-01 12:30:00               |
| proposed_end          | 2026-12-01 14:30:00               |
| change_reason         | Rescheduled due to missed session |

### Validation Rules

- A simulated session must belong to an existing scenario.
- Source session must belong to the scenario's base schedule.
- A newly generated session may have no source session.
- Exactly one activity reference is required.
- Proposed ending time must follow proposed starting time.
- Related academic records must belong to the same student.
- Proposed sessions must respect scenario constraints.
- Unscheduled activities must be reported separately.
- Original sessions must remain unchanged during simulation.

---

## 18. Java Data Type Mapping

| MariaDB Data Type   | Java Data Type                        | Notes                              |
| ------------------- | ------------------------------------- | ---------------------------------- |
| BIGINT              | Long / long                           | Entity identifiers                 |
| VARCHAR             | String                                | Text attributes                    |
| TEXT                | String                                | Longer descriptions                |
| INT                 | Integer / int                         | Durations, priorities and versions |
| TINYINT UNSIGNED    | Integer / int                         | Confidence and priority            |
| BOOLEAN             | Boolean / boolean                     | True or false                      |
| DATE                | LocalDate                             | Calendar dates                     |
| TIME                | LocalTime or dedicated boundary type  | Local availability times           |
| DATETIME            | LocalDateTime at persistence boundary | UTC convention                     |
| Absolute event time | Instant                               | Domain-level timestamp handling    |
| JSON                | Typed DTO or JsonNode                 | Structured simulation information  |

Nullable numeric values must use wrapper types
such as Integer or Long rather than primitive types.

Application-level status values should use
Java enum classes.

UTC conversion must be explicit when mapping
DATETIME columns to Instant values.

---

## 19. Proposed Java Enumerations

### CompletionStatus

```text
NOT_STARTED
IN_PROGRESS
COMPLETED
```

### TaskType

```text
ASSIGNMENT
EXAMINATION
STUDY
REVISION
OTHER
```

### TaskStatus

```text
PENDING
IN_PROGRESS
COMPLETED
CANCELLED
```

### RecoveryPlanStatus

```text
DRAFT
ACTIVE
COMPLETED
ARCHIVED
```

### RecoveryItemStatus

```text
PENDING
IN_PROGRESS
COMPLETED
CANCELLED
```

### ScheduleStatus

```text
DRAFT
ACTIVE
ARCHIVED
```

### SessionStatus

```text
PLANNED
COMPLETED
MISSED
CANCELLED
```

### ScenarioType

```text
MISSED_SESSION
REDUCED_AVAILABILITY
INCREASED_AVAILABILITY
DEADLINE_CHANGE
COMBINED
```

### ScenarioStatus

```text
DRAFT
GENERATED
ACCEPTED
DISCARDED
```

Enum values must be stored using their string names,
not their ordinal positions.

---

## 20. Calculated and Derived Information

The following information does not require dedicated
database columns in the initial implementation.

| Calculated Value            | Source                                 |
| --------------------------- | -------------------------------------- |
| Overall progress percentage | topic_progress and topics              |
| Subject progress percentage | subjects, topics and topic_progress    |
| Number of completed topics  | topic_progress                         |
| Number of incomplete topics | topics and topic_progress              |
| Upcoming deadlines          | academic_tasks                         |
| Overdue tasks               | academic_tasks and current time        |
| Available study minutes     | study_availability                     |
| Scheduled study minutes     | study_sessions                         |
| Learning route              | Directed graph and topological sorting |
| Eligible learning topics    | Graph dependencies and progress        |
| Blocked topics              | Graph dependencies and progress        |
| Learning debt               | Topic progress and dependency analysis |
| Current task priority       | Priority calculation algorithm         |
| Recovery processing order   | Binary min-heap                        |
| Schedule conflicts          | Scheduling validation algorithm        |
| Alternative study plan      | Simulation scheduling algorithm        |

### Progress Calculation

```text
Progress Percentage =
    Completed Topics / Total Topics * 100
```

If the total number of topics is zero, the interface
should display that no learning topics are available.

For API consistency, the proposed numeric value
for an empty topic collection is 0 percent.

A missing progress record counts as NOT_STARTED.

### Session Duration Calculation

```text
Session Duration =
    Session End Timestamp - Session Start Timestamp
```

Session durations are calculated in minutes.

### Historical Priority Values

The recovery_items.priority_key column records the
calculated recovery priority at generation or recalculation.

It must not be treated as an automatically updated
real-time priority without recalculation.

---

## 21. Common Validation Summary

| Validation            | Required Rule                            |
| --------------------- | ---------------------------------------- |
| Student identifiers   | Existing authorized student              |
| Subject names         | Non-empty and unique per student         |
| Topic names           | Non-empty and unique per subject         |
| Prerequisite edges    | Unique and non-self-referencing          |
| Graph dependencies    | Must not contain cycles                  |
| Confidence levels     | 0–100 or NULL                            |
| Task priorities       | 1–5                                      |
| Estimated durations   | Greater than zero                        |
| Status attributes     | Valid enumerated values                  |
| Email addresses       | Valid and unique                         |
| Availability periods  | Valid non-overlapping intervals          |
| Session periods       | Valid non-overlapping intervals          |
| Activity references   | Exactly one per session                  |
| Schedule versions     | At least 1                               |
| Simulation acceptance | Valid, current and transactional         |
| Student ownership     | All related records share the same owner |

---

## 22. Data Ownership Matrix

| Database Table       | Responsible Developer | Route Access     | Debt Access      | Simulator Access |
| -------------------- | --------------------- | ---------------- | ---------------- | ---------------- |
| students             | Shared                | Yes              | Yes              | Yes              |
| subjects             | Methmal               | Primary          | Read             | Read             |
| topics               | Methmal               | Primary          | Read             | Read             |
| topic_prerequisites  | Methmal               | Primary          | Read             | Read             |
| topic_progress       | Shared                | Yes              | Yes              | Yes              |
| academic_tasks       | Appu                  | Read if needed   | Primary          | Read             |
| recovery_plans       | Appu                  | Read if needed   | Primary          | Read             |
| recovery_items       | Appu                  | Read if needed   | Primary          | Read             |
| study_availability   | Samarathunga          | Read if needed   | Read if needed   | Primary          |
| study_schedules      | Samarathunga          | Read if needed   | Read if needed   | Primary          |
| study_sessions       | Samarathunga          | Read if needed   | Read if needed   | Primary          |
| simulation_scenarios | Samarathunga          | No direct access | No direct access | Primary          |
| simulation_sessions  | Samarathunga          | No direct access | No direct access | Primary          |

Primary indicates implementation responsibility.

This matrix defines module-level responsibilities,
not actual database user permissions.

Shared updates must be performed using agreed
services and repositories.

For example, accepting a scenario that changes an
academic deadline must use an authorized academic
task operation rather than bypassing task validation.

---

## 23. Data Security Standards

- All passwords must be securely hashed.
- Password hashes must not appear in public DTOs.
- Database credentials must not be stored in Git.
- SQL queries must use parameterized statements.
- Student ownership must be verified by the backend.
- Sensitive information must not appear in logs.
- Private database configuration remains local.
- Development datasets must use fictional student information.
- Application database permissions must follow least privilege.
- Destructive operations must be controlled.
- Multi-record operations must use transactions.

---

## 24. Data Dictionary Verification Checklist

- [ ] All 13 entities match the ER diagram.
- [ ] Every entity has a primary key.
- [ ] Every foreign key references a valid parent key.
- [ ] Identifier data types are consistent.
- [ ] Nullable attributes are clearly defined.
- [ ] Default values are documented.
- [ ] Status values are standardized.
- [ ] Composite ownership constraints are documented.
- [ ] Duration units are consistent.
- [ ] Timestamp conventions are consistent.
- [ ] Confidence range is documented.
- [ ] Task priority range is documented.
- [ ] Simulation data remains separate.
- [ ] Java data type mappings are defined.
- [ ] MariaDB compatibility has been verified.
- [ ] All team members have reviewed the dictionary.

---

## 25. Pending Design Decisions

The following details must be finalized during
subsequent Phase 3 and Phase 4 activities:

- Final confidence thresholds.
- Learning debt detection criteria.
- Recovery priority calculation formula.
- Priority tie-breaking rules.
- Study session splitting rules.
- Midnight boundary handling and JDBC mapping.
- Simulation JSON validation contracts.
- Authentication implementation.
- Shared Java model ownership.
- Transaction implementation.
- Historical record deletion and retention rules.
- Exact physical SQL constraint syntax.
- MariaDB version compatibility.
- Team review and approval.

---

## 26. Reference Documents

- Approved StudyRoute Coursework Proposal
- NIBM PDSA Coursework Assessment Announcement
- [System Architecture](system-architecture.md)
- [Entity Relationship Diagram](entity-relationship-diagram.md)
- [Relational Database Schema](relational-database-schema.md)
- [Functional Requirements](../requirements/functional-requirements.md)
- [Non-Functional Requirements](../requirements/non-functional-requirements.md)
- [Feature Allocation](../requirements/feature-allocation.md)
- [Project Scope](../requirements/project-scope.md)

---

<div align="center">

**StudyRoute — Data Dictionary**

Programming, Data Structures and Algorithms

Higher National Diploma in Software Engineering

National Institute of Business Management

</div>
