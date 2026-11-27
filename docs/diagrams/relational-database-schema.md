# StudyRoute — Relational Database Schema

> An Intelligent Study Planning and Learning Path Tool

## 1. Document Information

| Item                       | Details                                         |
| -------------------------- | ----------------------------------------------- |
| Project                    | StudyRoute                                      |
| Institution                | National Institute of Business Management       |
| Programme                  | Higher National Diploma in Software Engineering |
| Module                     | Programming, Data Structures and Algorithms     |
| Development Phase          | Phase 3 — Shared System Design                  |
| Document Version           | 1.0                                             |
| Document Status            | Draft for Team Review                           |
| Database Management System | MariaDB                                         |
| Database Name              | studyroute                                      |
| Storage Engine             | InnoDB                                          |
| Character Set              | utf8mb4                                         |
| Collation                  | utf8mb4_unicode_ci                              |
| Number of Relations        | 13                                              |

---

## 2. Introduction

This document defines the proposed relational database
schema for StudyRoute.

The schema is derived from the Entity Relationship
Diagram and supports the three innovative features
identified in the approved coursework proposal.

The database will maintain consistent student information,
academic topics, prerequisite relationships, academic
tasks, learning progress, recovery activities, study
schedules and hypothetical simulation scenarios.

The schema supports independent feature development
while maintaining shared data integrity.

---

## 3. Relational Schema Notation

| Symbol | Meaning            |
| ------ | ------------------ |
| PK     | Primary Key        |
| FK     | Foreign Key        |
| UK     | Unique Key         |
| NN     | NOT NULL           |
| AI     | AUTO_INCREMENT     |
| NULL   | Optional attribute |
| CK     | Check Constraint   |

A composite key consists of multiple attributes.

Composite foreign keys are used to ensure that related
academic records belong to the same student.

Attributes identified as foreign keys must reference
valid records in their corresponding parent relations.

---

## 4. Complete Relational Schema

### 4.1 STUDENTS

```text
STUDENTS(
    student_id PK,
    full_name,
    email UK,
    password_hash,
    timezone,
    created_at,
    updated_at
)
```

### 4.2 SUBJECTS

```text
SUBJECTS(
    subject_id PK,
    student_id FK,
    subject_name,
    description,
    created_at,
    updated_at
)
```

### 4.3 TOPICS

```text
TOPICS(
    topic_id PK,
    student_id FK,
    subject_id FK,
    topic_name,
    description,
    estimated_minutes,
    created_at,
    updated_at
)
```

### 4.4 TOPIC_PREREQUISITES

```text
TOPIC_PREREQUISITES(
    student_id PK, FK,
    prerequisite_topic_id PK, FK,
    dependent_topic_id PK, FK,
    created_at
)
```

### 4.5 TOPIC_PROGRESS

```text
TOPIC_PROGRESS(
    student_id PK, FK,
    topic_id PK, FK,
    completion_status,
    confidence_level,
    completed_at,
    updated_at
)
```

### 4.6 ACADEMIC_TASKS

```text
ACADEMIC_TASKS(
    task_id PK,
    student_id FK,
    subject_id FK,
    topic_id FK,
    title,
    description,
    task_type,
    deadline,
    priority_level,
    estimated_minutes,
    task_status,
    completed_at,
    created_at,
    updated_at
)
```

### 4.7 RECOVERY_PLANS

```text
RECOVERY_PLANS(
    recovery_plan_id PK,
    student_id FK,
    plan_title,
    plan_status,
    generated_at,
    updated_at
)
```

### 4.8 RECOVERY_ITEMS

```text
RECOVERY_ITEMS(
    recovery_item_id PK,
    student_id FK,
    recovery_plan_id FK,
    topic_id FK,
    activity_title,
    recommendation,
    debt_reason,
    priority_key,
    estimated_minutes,
    recovery_status,
    completed_at,
    created_at,
    updated_at
)
```

### 4.9 STUDY_AVAILABILITY

```text
STUDY_AVAILABILITY(
    availability_id PK,
    student_id FK,
    available_date,
    start_time,
    end_time,
    is_preferred,
    created_at,
    updated_at
)
```

### 4.10 STUDY_SCHEDULES

```text
STUDY_SCHEDULES(
    schedule_id PK,
    student_id FK,
    schedule_name,
    start_date,
    end_date,
    schedule_status,
    version,
    generated_at,
    updated_at
)
```

### 4.11 STUDY_SESSIONS

```text
STUDY_SESSIONS(
    session_id PK,
    student_id FK,
    schedule_id FK,
    topic_id FK,
    task_id FK,
    recovery_item_id FK,
    starts_at,
    ends_at,
    session_status,
    completed_at,
    created_at,
    updated_at
)
```

### 4.12 SIMULATION_SCENARIOS

```text
SIMULATION_SCENARIOS(
    scenario_id PK,
    student_id FK,
    base_schedule_id FK,
    accepted_schedule_id FK,
    base_schedule_version,
    scenario_name,
    scenario_type,
    description,
    changes_json,
    result_summary_json,
    scenario_status,
    created_at,
    accepted_at
)
```

### 4.13 SIMULATION_SESSIONS

```text
SIMULATION_SESSIONS(
    simulation_session_id PK,
    student_id FK,
    scenario_id FK,
    source_session_id FK,
    topic_id FK,
    task_id FK,
    recovery_item_id FK,
    proposed_start,
    proposed_end,
    change_reason,
    created_at
)
```

---

## 5. Primary Key Definitions

| Relation             | Primary Key                                           | Key Type  |
| -------------------- | ----------------------------------------------------- | --------- |
| students             | student_id                                            | Single    |
| subjects             | subject_id                                            | Single    |
| topics               | topic_id                                              | Single    |
| topic_prerequisites  | student_id, prerequisite_topic_id, dependent_topic_id | Composite |
| topic_progress       | student_id, topic_id                                  | Composite |
| academic_tasks       | task_id                                               | Single    |
| recovery_plans       | recovery_plan_id                                      | Single    |
| recovery_items       | recovery_item_id                                      | Single    |
| study_availability   | availability_id                                       | Single    |
| study_schedules      | schedule_id                                           | Single    |
| study_sessions       | session_id                                            | Single    |
| simulation_scenarios | scenario_id                                           | Single    |
| simulation_sessions  | simulation_session_id                                 | Single    |

Single identifier primary keys will use BIGINT
with AUTO_INCREMENT.

Composite primary keys will be assigned using existing
student and topic identifiers.

Primary key values must remain stable throughout the
lifetime of their associated records.

---

## 6. Foreign Key Definitions

### 6.1 Student Ownership

Every student-owned relation contains a student_id
attribute.

The following relations will reference students:

- subjects
- topics
- topic_prerequisites
- topic_progress
- academic_tasks
- recovery_plans
- recovery_items
- study_availability
- study_schedules
- study_sessions
- simulation_scenarios
- simulation_sessions

General relationship:

```text
child.student_id
    REFERENCES students.student_id
```

### 6.2 Academic Relationships

| Child Relation      | Foreign Key                       | Referenced Relation and Key              |
| ------------------- | --------------------------------- | ---------------------------------------- |
| topics              | student_id, subject_id            | subjects(student_id, subject_id)         |
| topic_prerequisites | student_id, prerequisite_topic_id | topics(student_id, topic_id)             |
| topic_prerequisites | student_id, dependent_topic_id    | topics(student_id, topic_id)             |
| topic_progress      | student_id, topic_id              | topics(student_id, topic_id)             |
| academic_tasks      | student_id, subject_id            | subjects(student_id, subject_id)         |
| academic_tasks      | student_id, subject_id, topic_id  | topics(student_id, subject_id, topic_id) |

The composite academic task foreign key ensures that
an associated topic belongs to the selected subject
and student.

The topic_id attribute in academic_tasks is optional.

### 6.3 Recovery Relationships

| Child Relation | Foreign Key                  | Referenced Relation and Key                  |
| -------------- | ---------------------------- | -------------------------------------------- |
| recovery_items | student_id, recovery_plan_id | recovery_plans(student_id, recovery_plan_id) |
| recovery_items | student_id, topic_id         | topics(student_id, topic_id)                 |

### 6.4 Scheduling Relationships

| Child Relation | Foreign Key                  | Referenced Relation and Key                  |
| -------------- | ---------------------------- | -------------------------------------------- |
| study_sessions | student_id, schedule_id      | study_schedules(student_id, schedule_id)     |
| study_sessions | student_id, topic_id         | topics(student_id, topic_id)                 |
| study_sessions | student_id, task_id          | academic_tasks(student_id, task_id)          |
| study_sessions | student_id, recovery_item_id | recovery_items(student_id, recovery_item_id) |

The topic_id, task_id and recovery_item_id attributes
are individually optional.

However, exactly one must be specified for each session.

### 6.5 Simulation Relationships

| Child Relation       | Foreign Key                      | Referenced Relation and Key                   |
| -------------------- | -------------------------------- | --------------------------------------------- |
| simulation_scenarios | student_id, base_schedule_id     | study_schedules(student_id, schedule_id)      |
| simulation_scenarios | student_id, accepted_schedule_id | study_schedules(student_id, schedule_id)      |
| simulation_sessions  | student_id, scenario_id          | simulation_scenarios(student_id, scenario_id) |
| simulation_sessions  | student_id, source_session_id    | study_sessions(student_id, session_id)        |
| simulation_sessions  | student_id, topic_id             | topics(student_id, topic_id)                  |
| simulation_sessions  | student_id, task_id              | academic_tasks(student_id, task_id)           |
| simulation_sessions  | student_id, recovery_item_id     | recovery_items(student_id, recovery_item_id)  |

The accepted_schedule_id attribute is optional until
a simulation is accepted.

The source_session_id attribute is optional because
a simulation may generate completely new sessions.

The application must additionally verify that any
source session belongs to the scenario's base schedule.

---

## 7. Unique Key Definitions

| Relation             | Unique Attributes                                | Purpose                                                             |
| -------------------- | ------------------------------------------------ | ------------------------------------------------------------------- |
| students             | email                                            | Prevent duplicate accounts                                          |
| subjects             | student_id, subject_id                           | Ownership reference                                                 |
| subjects             | student_id, subject_name                         | Prevent duplicate subject names                                     |
| topics               | student_id, topic_id                             | Ownership reference                                                 |
| topics               | student_id, subject_id, topic_id                 | Academic task reference                                             |
| topics               | student_id, subject_id, topic_name               | Prevent duplicate topic names within a subject                      |
| academic_tasks       | student_id, task_id                              | Ownership reference                                                 |
| recovery_plans       | student_id, recovery_plan_id                     | Ownership reference                                                 |
| recovery_items       | student_id, recovery_item_id                     | Ownership reference                                                 |
| study_availability   | student_id, available_date, start_time, end_time | Prevent duplicate availability periods                              |
| study_schedules      | student_id, schedule_id                          | Ownership reference                                                 |
| study_sessions       | student_id, session_id                           | Ownership reference                                                 |
| simulation_scenarios | student_id, scenario_id                          | Ownership reference                                                 |
| simulation_scenarios | accepted_schedule_id                             | Prevent multiple scenarios from claiming the same accepted schedule |

Duplicate prerequisite edges are prevented through
the composite primary key.

Duplicate topic progress records are prevented through
the composite primary key.

Some composite unique keys intentionally include
existing primary key attributes to support student
ownership foreign key constraints.

---

## 8. Proposed Data Type Standards

| Attribute Category             | MariaDB Data Type |
| ------------------------------ | ----------------- |
| Entity identifiers             | BIGINT            |
| Foreign key identifiers        | BIGINT            |
| Full names                     | VARCHAR(150)      |
| Email addresses                | VARCHAR(254)      |
| Password hashes                | VARCHAR(255)      |
| Subject and topic names        | VARCHAR(150)      |
| Activity titles                | VARCHAR(200)      |
| Descriptions                   | TEXT              |
| Status values                  | VARCHAR(30)       |
| Type values                    | VARCHAR(30)       |
| Estimated durations            | INT               |
| Confidence levels              | TINYINT UNSIGNED  |
| Task priority levels           | TINYINT UNSIGNED  |
| Calculated priority keys       | INT               |
| Schedule versions              | INT               |
| Boolean values                 | BOOLEAN           |
| Calendar dates                 | DATE              |
| Local study availability times | TIME              |
| Event timestamps               | DATETIME          |
| Timezone identifiers           | VARCHAR(100)      |
| Variable simulation data       | JSON              |

Exact attribute lengths, default values and nullable
attributes will be documented in the Data Dictionary.

All corresponding primary and foreign key identifiers
must use compatible database data types.

Java applications will represent BIGINT identifiers
using Long or long.

---

## 9. Domain Constraints

### 9.1 Student Constraints

- Full name must not be empty.
- Email must be unique.
- Email must follow a valid format.
- Password hashes must not be null.
- Timezone must be a supported IANA timezone identifier.

### 9.2 Topic Constraints

```text
estimated_minutes > 0
```

Every topic must belong to an existing subject.

### 9.3 Prerequisite Constraints

```text
prerequisite_topic_id != dependent_topic_id
```

Duplicate prerequisite relationships are prohibited.

Circular dependencies must be rejected through
Java graph validation.

### 9.4 Learning Progress Constraints

```text
0 <= confidence_level <= 100
```

Confidence may be null when no assessment exists.

Permitted completion statuses:

- NOT_STARTED
- IN_PROGRESS
- COMPLETED

A missing progress record is treated as NOT_STARTED.

### 9.5 Academic Task Constraints

```text
1 <= priority_level <= 5
estimated_minutes > 0
```

Permitted task types:

- ASSIGNMENT
- EXAMINATION
- STUDY
- REVISION
- OTHER

Permitted task statuses:

- PENDING
- IN_PROGRESS
- COMPLETED
- CANCELLED

Assignment and examination tasks require a deadline.

A deadline may be optional for other academic tasks.

### 9.6 Recovery Plan Constraints

Permitted plan statuses:

- DRAFT
- ACTIVE
- COMPLETED
- ARCHIVED

### 9.7 Recovery Item Constraints

```text
estimated_minutes > 0
```

Permitted recovery statuses:

- PENDING
- IN_PROGRESS
- COMPLETED
- CANCELLED

Smaller priority keys represent higher priorities.

The exact priority calculation formula will be
defined during algorithm design.

### 9.8 Availability Constraints

```text
start_time < end_time
```

Availability periods must not overlap for the same
student and date.

Periods crossing midnight must be represented using
separate daily intervals.

The midnight boundary representation must be
finalized before implementation.

### 9.9 Schedule Constraints

```text
start_date <= end_date
version >= 1
```

Permitted schedule statuses:

- DRAFT
- ACTIVE
- ARCHIVED

Only one active schedule per student is permitted
under the initial application design.

### 9.10 Study Session Constraints

```text
starts_at < ends_at

Number of non-null activity references = 1
```

Activity references:

- topic_id
- task_id
- recovery_item_id

Permitted session statuses:

- PLANNED
- COMPLETED
- MISSED
- CANCELLED

Planned sessions must respect study availability,
schedule boundaries and applicable prerequisites.

### 9.11 Simulation Scenario Constraints

```text
base_schedule_version >= 1
```

Permitted scenario types:

- MISSED_SESSION
- REDUCED_AVAILABILITY
- INCREASED_AVAILABILITY
- DEADLINE_CHANGE
- COMBINED

Permitted scenario statuses:

- DRAFT
- GENERATED
- ACCEPTED
- DISCARDED

An accepted scenario must reference a revised schedule.

The accepted schedule must differ from the base
schedule.

Non-accepted scenarios must not reference an
accepted schedule.

### 9.12 Simulation Session Constraints

```text
proposed_start < proposed_end

Number of non-null activity references = 1
```

Simulated sessions must reference valid academic
activities belonging to the same student.

---

## 10. Database and Application Validation

Some constraints can be enforced directly by MariaDB.

Other constraints require Java business logic and
transaction management.

| Validation Rule                         | Enforcement          |
| --------------------------------------- | -------------------- |
| Unique primary keys                     | Database             |
| Unique email addresses                  | Database             |
| Valid foreign keys                      | Database             |
| Student ownership relationships         | Database and backend |
| Duplicate prerequisite edges            | Database             |
| Self-referencing prerequisites          | Database and backend |
| Circular prerequisite relationships     | Java graph algorithm |
| Confidence range                        | Database and backend |
| Positive durations                      | Database and backend |
| Valid status values                     | Database and backend |
| Exactly one activity per session        | Database and backend |
| Overlapping availability periods        | Backend transaction  |
| Overlapping study sessions              | Backend transaction  |
| One active schedule per student         | Backend transaction  |
| Session availability validation         | Backend              |
| Prerequisite-aware scheduling           | Java algorithms      |
| Source session belongs to base schedule | Backend              |
| Scenario version validation             | Backend transaction  |
| Student authorization                   | Backend              |

Cross-record validations must be performed within
appropriate transactions.

Student-level locking or another agreed concurrency
control strategy must be used for operations where
simultaneous requests could violate integrity.

---

## 11. Referential Action Strategy

The initial schema will use conservative deletion
policies to avoid accidental loss of academic data.

| Relationship                                | ON DELETE | ON UPDATE |
| ------------------------------------------- | --------- | --------- |
| students to owned records                   | RESTRICT  | RESTRICT  |
| subjects to topics                          | RESTRICT  | RESTRICT  |
| subjects to academic_tasks                  | RESTRICT  | RESTRICT  |
| topics to topic_prerequisites               | CASCADE   | RESTRICT  |
| topics to topic_progress                    | CASCADE   | RESTRICT  |
| topics to academic_tasks                    | RESTRICT  | RESTRICT  |
| topics to recovery_items                    | RESTRICT  | RESTRICT  |
| recovery_plans to recovery_items            | RESTRICT  | RESTRICT  |
| study_schedules to study_sessions           | RESTRICT  | RESTRICT  |
| study_schedules to simulation_scenarios     | RESTRICT  | RESTRICT  |
| simulation_scenarios to simulation_sessions | CASCADE   | RESTRICT  |
| academic activities to scheduled sessions   | RESTRICT  | RESTRICT  |
| academic activities to simulated sessions   | RESTRICT  | RESTRICT  |
| study_sessions to simulation_sessions       | RESTRICT  | RESTRICT  |

### RESTRICT

Prevents deletion or modification of a referenced
record when dependent records exist.

### CASCADE

Automatically removes dependent records when the
parent record is deleted.

Cascade deletion is limited to dependent records
that have no independent historical purpose.

Accepted schedules and simulation history must not
be removed through unrestricted deletion operations.

Application services must provide meaningful messages
when deletion is prevented by dependent records.

---

## 12. Database Indexing Strategy

| Relation             | Proposed Index                                |
| -------------------- | --------------------------------------------- |
| subjects             | student_id, subject_name                      |
| topics               | student_id, subject_id                        |
| topic_prerequisites  | student_id, dependent_topic_id                |
| topic_progress       | student_id, completion_status                 |
| academic_tasks       | student_id, task_status, deadline             |
| academic_tasks       | student_id, subject_id                        |
| recovery_plans       | student_id, plan_status                       |
| recovery_items       | student_id, recovery_plan_id, priority_key    |
| study_availability   | student_id, available_date, start_time        |
| study_schedules      | student_id, schedule_status                   |
| study_sessions       | student_id, schedule_id, starts_at            |
| simulation_scenarios | student_id, base_schedule_id, scenario_status |
| simulation_sessions  | student_id, scenario_id, proposed_start       |

Primary keys and unique constraints already create
supporting indexes.

Duplicate or unnecessary indexes should be avoided
during physical database implementation.

Database indexing improves record retrieval but must
not replace the project's required graph and heap
implementations.

---

## 13. Date and Time Conventions

StudyRoute will distinguish between local calendar
information and absolute timestamps.

### Local Calendar Information

The following values represent student-local dates
and times:

- Study availability dates
- Study availability start and end times
- Schedule start dates
- Schedule end dates

### Absolute Timestamps

The following values will use a consistent UTC
storage convention:

- Academic deadlines
- Study session timestamps
- Simulated session timestamps
- Record creation timestamps
- Record update timestamps
- Completion timestamps
- Scenario acceptance timestamps

The Java backend will convert absolute timestamps
to the student's configured timezone for display.

Schedule date-range and availability validation must
convert timestamps to the student's local timezone
before comparison.

The default timezone for the initial Sri Lankan
development dataset will be Asia/Colombo.

---

## 14. Database Normalization

### 14.1 First Normal Form

- Each relation contains uniquely identifiable records.
- Repeating groups are stored as separate records.
- Academic relationships are represented through keys.

### 14.2 Second Normal Form

- Non-key attributes in composite-key relations must
  depend on the complete key.
- Prerequisite relationships are separated from topics.
- Individual recovery activities are separated from
  recovery plans.
- Study sessions are separated from study schedules.

### 14.3 Third Normal Form

- Student details are separated from academic records.
- Subject details are separated from topic details.
- Recovery plan details are separated from individual
  revision activities.
- Simulation details are separated from simulated
  sessions.

Student ownership identifiers are intentionally
repeated in selected relations to support composite
foreign key validation.

These controlled redundancies must be reviewed
against strict normalization principles and justified
as integrity-related design decisions.

Variable simulation inputs and summaries are stored
as JSON rather than creating an excessive number of
scenario-specific relations.

Core academic relationships remain relational.

---

## 15. Transaction Management

### 15.1 Prerequisite Creation

```text
BEGIN TRANSACTION

Acquire appropriate student-level lock
Validate student ownership
Validate prerequisite and dependent topics
Check for duplicate relationship
Construct candidate graph
Detect circular dependencies

IF graph is valid:
    Insert prerequisite relationship
    COMMIT
ELSE:
    ROLLBACK
```

### 15.2 Recovery Plan Generation

```text
BEGIN TRANSACTION

Validate academic data
Create recovery plan
Insert generated recovery items

IF all operations succeed:
    COMMIT
ELSE:
    ROLLBACK
```

### 15.3 Study Schedule Generation

```text
BEGIN TRANSACTION

Acquire appropriate student-level lock
Validate student availability
Validate academic activities
Generate feasible schedule
Insert schedule
Insert study sessions

IF schedule is activated:
    Archive previous active schedule

IF all operations succeed:
    COMMIT
ELSE:
    ROLLBACK
```

### 15.4 Simulation Acceptance

```text
BEGIN TRANSACTION

Acquire appropriate student-level lock
Retrieve scenario
Validate scenario ownership
Validate scenario status
Validate base schedule version
Validate current academic progress
Validate prerequisites
Validate proposed deadline and availability changes
Validate simulated study sessions

Create revised schedule
Insert revised study sessions
Apply explicitly approved academic changes
Archive previous active schedule if required
Activate revised schedule
Update simulation status
Record accepted schedule identifier

IF all operations succeed:
    COMMIT
ELSE:
    ROLLBACK
```

Schedule-changing operations must increment the
applicable schedule version.

Archived schedules and their historical sessions
must remain protected from normal editing.

A version check does not detect every change to
related academic records. Therefore, current
prerequisites, deadlines, progress and availability
must also be revalidated.

---

## 16. Database Table Creation Order

Database tables must be created in dependency order.

| Order | Relation             |
| ----- | -------------------- |
| 01    | students             |
| 02    | subjects             |
| 03    | topics               |
| 04    | topic_prerequisites  |
| 05    | topic_progress       |
| 06    | academic_tasks       |
| 07    | recovery_plans       |
| 08    | recovery_items       |
| 09    | study_availability   |
| 10    | study_schedules      |
| 11    | study_sessions       |
| 12    | simulation_scenarios |
| 13    | simulation_sessions  |

This sequence ensures that referenced parent tables
exist before dependent foreign keys are created.

Destructive development reset operations, if required,
must follow the reverse dependency order.

Database initialization and schema management must
use an authorized administrative database connection.

The normal application database account should
retain only the permissions required for application
data operations.

---

## 17. Proposed Database Script Organization

```text
database/
├── setup.sql
├── schema.sql
├── seed.sql
└── validation.sql
```

### setup.sql

Creates the StudyRoute database.

This file already exists in the shared repository.

### schema.sql

Creates the database tables, keys, constraints
and indexes.

### seed.sql

Inserts fictional sample academic data for
development and demonstration purposes.

No real student credentials should be included.

### validation.sql

Contains queries for verifying the database
structure, constraints and sample records.

The additional SQL files will be implemented
during Phase 4.

Actual passwords and private database credentials
must never be included in these scripts.

---

## 18. Feature Ownership and Schema Responsibilities

| Relation             | Responsible Developer |
| -------------------- | --------------------- |
| students             | Shared                |
| subjects             | Methmal               |
| topics               | Methmal               |
| topic_prerequisites  | Methmal               |
| topic_progress       | Shared                |
| academic_tasks       | Appu                  |
| recovery_plans       | Appu                  |
| recovery_items       | Appu                  |
| study_availability   | Samarathunga          |
| study_schedules      | Samarathunga          |
| study_sessions       | Samarathunga          |
| simulation_scenarios | Samarathunga          |
| simulation_sessions  | Samarathunga          |

All developers must use the same database schema.

Each developer maintains an independent local
MariaDB database on their own computer.

The common SQL scripts will ensure consistent
database structures across development environments.

Individual developers must not introduce conflicting
schema changes without team coordination.

---

## 19. Data Structure Integration

### 19.1 Directed Graph

Database inputs:

- topics
- topic_prerequisites
- topic_progress

Java representations:

- Topic vertices
- Directed prerequisite edges
- Adjacency lists
- Indegree information
- Processing queue

Expected outputs:

- Valid learning sequences
- Eligible learning topics
- Blocked topic explanations
- Circular dependency detection

### 19.2 Binary Min-Heap

Database inputs:

- academic_tasks
- recovery_items
- topic_progress
- topic_prerequisites

Java representations:

- Priority-based task objects
- Array-based binary min-heap
- Calculated priority keys

Expected outputs:

- Prioritized academic tasks
- Recommended revision activities
- Learning debt recovery order

### 19.3 Scenario Scheduling

Database inputs:

- study_availability
- study_schedules
- study_sessions
- academic_tasks
- topics
- topic_prerequisites
- topic_progress
- recovery_items

Java representations:

- Independent scenario state
- Available study intervals
- Prerequisite-aware activity sequences
- Priority-based task collections
- Generated schedule results

Expected outputs:

- Alternative study schedules
- Scheduling conflicts
- Deadline risks
- Unscheduled activities
- Original and revised schedule comparisons

The relational database stores persistent information.

The custom Java data structures and algorithms perform
the core computational processing.

---

## 20. Database Validation Plan

| Test ID | Validation Scenario                              | Expected Result                    |
| ------- | ------------------------------------------------ | ---------------------------------- |
| DBT-001 | Insert duplicate student email                   | Rejected                           |
| DBT-002 | Insert topic with invalid subject                | Rejected                           |
| DBT-003 | Insert cross-student topic reference             | Rejected                           |
| DBT-004 | Insert duplicate prerequisite edge               | Rejected                           |
| DBT-005 | Insert self-referencing prerequisite             | Rejected                           |
| DBT-006 | Create circular prerequisite relationship        | Rejected by Java service           |
| DBT-007 | Insert confidence above 100                      | Rejected                           |
| DBT-008 | Insert negative estimated duration               | Rejected                           |
| DBT-009 | Insert invalid task priority                     | Rejected                           |
| DBT-010 | Create overlapping availability                  | Rejected by backend                |
| DBT-011 | Create session without activity reference        | Rejected                           |
| DBT-012 | Create session with multiple activity references | Rejected                           |
| DBT-013 | Create session with invalid time range           | Rejected                           |
| DBT-014 | Create overlapping planned sessions              | Rejected by backend                |
| DBT-015 | Access another student's academic data           | Rejected by backend                |
| DBT-016 | Accept outdated simulation                       | Rejected or requires recalculation |
| DBT-017 | Discard simulation                               | Original data remains unchanged    |
| DBT-018 | Fail during scenario acceptance                  | Transaction rolled back            |
| DBT-019 | Delete referenced academic record                | Restricted                         |
| DBT-020 | Activate multiple schedules concurrently         | Integrity preserved                |

These tests will be executed after database and
backend implementation.

---

## 21. Pending Implementation Decisions

The following details will be finalized before
executing the physical SQL schema:

- Complete data dictionary
- Exact column lengths and default values
- Nullable attribute definitions
- MariaDB version compatibility verification
- Final check constraint syntax
- Authentication implementation
- Database migration procedure
- Confidence assessment thresholds
- Recovery priority calculation formula
- Simulation JSON contracts
- Midnight boundary handling
- Final transaction and locking implementation
- Sample dataset preparation
- Team review and approval

---

## 22. Design Justification

The proposed relational schema provides a shared
academic data foundation for all three innovative
features.

Composite primary keys prevent duplicate prerequisite
relationships and progress records.

Composite foreign keys help maintain student-specific
data integrity across related academic records.

The separation of study schedules and simulation
scenarios protects original study plans during
hypothetical recalculation.

Database constraints and Java validation work together
to prevent invalid academic and scheduling information.

The schema supports the approved directed graph,
topological sorting, cycle detection and binary
min-heap implementations without replacing their
algorithmic processing with database queries.

---

## 23. Reference Documents

- Approved StudyRoute Coursework Proposal
- NIBM PDSA Coursework Assessment Announcement
- [System Architecture](system-architecture.md)
- [Entity Relationship Diagram](entity-relationship-diagram.md)
- [Functional Requirements](../requirements/functional-requirements.md)
- [Non-Functional Requirements](../requirements/non-functional-requirements.md)
- [Feature Allocation](../requirements/feature-allocation.md)
- [Project Scope](../requirements/project-scope.md)

---

<div align="center">

**StudyRoute — Relational Database Design**

Programming, Data Structures and Algorithms

Higher National Diploma in Software Engineering

National Institute of Business Management

</div>
