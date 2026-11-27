# StudyRoute — Entity Relationship Diagram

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
| Database Design            | Relational Database                             |

---

## 2. Introduction

This document defines the proposed Entity Relationship
Diagram for StudyRoute.

The database architecture is designed to support the
three innovative features identified in the approved
coursework proposal:

1. Prerequisite-Aware Learning Route Generator
2. Learning Debt Detector and Recovery Planner
3. What-If Study Route Simulator

The database provides a shared source of academic
information while allowing each developer to implement
their assigned feature independently.

---

## 3. Database Design Objectives

- Maintain consistent academic information.
- Support prerequisite-based learning relationships.
- Support directed graph construction.
- Record topic completion and confidence levels.
- Support academic task prioritization.
- Support assignment and examination deadlines.
- Maintain study availability information.
- Support daily and weekly study schedules.
- Support learning debt recovery activities.
- Support hypothetical study scenarios.
- Preserve original schedules during simulations.
- Maintain referential integrity.
- Prevent unnecessary data duplication.
- Maintain student-specific data isolation.
- Support independent feature development.

---

## 4. Database Entity Overview

The proposed database contains 13 entities.

| ID  | Entity               | Purpose                                        |
| --- | -------------------- | ---------------------------------------------- |
| E01 | students             | Student accounts and profile information       |
| E02 | subjects             | Academic subjects                              |
| E03 | topics               | Learning topics belonging to subjects          |
| E04 | topic_prerequisites  | Directed prerequisite relationships            |
| E05 | topic_progress       | Topic completion and confidence information    |
| E06 | academic_tasks       | Assignments, examinations and study activities |
| E07 | recovery_plans       | Learning debt recovery plans                   |
| E08 | recovery_items       | Individual recovery and revision activities    |
| E09 | study_availability   | Available and preferred study periods          |
| E10 | study_schedules      | Original and accepted study schedules          |
| E11 | study_sessions       | Individual scheduled study activities          |
| E12 | simulation_scenarios | Hypothetical study scenarios                   |
| E13 | simulation_sessions  | Alternative simulated study sessions           |

---

## 5. Complete Entity Relationship Diagram

```mermaid
erDiagram

    STUDENTS ||--o{ SUBJECTS : owns
    STUDENTS ||--o{ RECOVERY_PLANS : creates
    STUDENTS ||--o{ STUDY_AVAILABILITY : defines
    STUDENTS ||--o{ STUDY_SCHEDULES : maintains

    SUBJECTS ||--o{ TOPICS : contains
    SUBJECTS ||--o{ ACADEMIC_TASKS : includes

    TOPICS ||--o{ TOPIC_PREREQUISITES : prerequisite
    TOPICS ||--o{ TOPIC_PREREQUISITES : dependent
    TOPICS ||--o| TOPIC_PROGRESS : tracks
    TOPICS o|--o{ ACADEMIC_TASKS : associated_with
    TOPICS ||--o{ RECOVERY_ITEMS : requires_revision

    RECOVERY_PLANS ||--o{ RECOVERY_ITEMS : contains

    STUDY_SCHEDULES ||--o{ STUDY_SESSIONS : contains

    TOPICS o|--o{ STUDY_SESSIONS : schedules
    ACADEMIC_TASKS o|--o{ STUDY_SESSIONS : schedules
    RECOVERY_ITEMS o|--o{ STUDY_SESSIONS : schedules

    STUDY_SCHEDULES ||--o{ SIMULATION_SCENARIOS : base_schedule
    STUDY_SCHEDULES o|--o| SIMULATION_SCENARIOS : accepted_schedule

    SIMULATION_SCENARIOS ||--o{ SIMULATION_SESSIONS : generates
    STUDY_SESSIONS o|--o{ SIMULATION_SESSIONS : original_session

    TOPICS o|--o{ SIMULATION_SESSIONS : simulates
    ACADEMIC_TASKS o|--o{ SIMULATION_SESSIONS : simulates
    RECOVERY_ITEMS o|--o{ SIMULATION_SESSIONS : simulates

    STUDENTS {
        bigint student_id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        varchar timezone
        datetime created_at
        datetime updated_at
    }

    SUBJECTS {
        bigint subject_id PK
        bigint student_id FK
        varchar subject_name
        text description
        datetime created_at
        datetime updated_at
    }

    TOPICS {
        bigint topic_id PK
        bigint student_id FK
        bigint subject_id FK
        varchar topic_name
        text description
        int estimated_minutes
        datetime created_at
        datetime updated_at
    }

    TOPIC_PREREQUISITES {
        bigint student_id PK,FK
        bigint prerequisite_topic_id PK,FK
        bigint dependent_topic_id PK,FK
        datetime created_at
    }

    TOPIC_PROGRESS {
        bigint student_id PK,FK
        bigint topic_id PK,FK
        varchar completion_status
        int confidence_level
        datetime completed_at
        datetime updated_at
    }

    ACADEMIC_TASKS {
        bigint task_id PK
        bigint student_id FK
        bigint subject_id FK
        bigint topic_id FK
        varchar title
        text description
        varchar task_type
        datetime deadline
        int priority_level
        int estimated_minutes
        varchar task_status
        datetime completed_at
        datetime created_at
        datetime updated_at
    }

    RECOVERY_PLANS {
        bigint recovery_plan_id PK
        bigint student_id FK
        varchar plan_title
        varchar plan_status
        datetime generated_at
        datetime updated_at
    }

    RECOVERY_ITEMS {
        bigint recovery_item_id PK
        bigint student_id FK
        bigint recovery_plan_id FK
        bigint topic_id FK
        varchar activity_title
        text recommendation
        text debt_reason
        int priority_key
        int estimated_minutes
        varchar recovery_status
        datetime completed_at
        datetime created_at
        datetime updated_at
    }

    STUDY_AVAILABILITY {
        bigint availability_id PK
        bigint student_id FK
        date available_date
        time start_time
        time end_time
        boolean is_preferred
        datetime created_at
        datetime updated_at
    }

    STUDY_SCHEDULES {
        bigint schedule_id PK
        bigint student_id FK
        varchar schedule_name
        date start_date
        date end_date
        varchar schedule_status
        int version
        datetime generated_at
        datetime updated_at
    }

    STUDY_SESSIONS {
        bigint session_id PK
        bigint student_id FK
        bigint schedule_id FK
        bigint topic_id FK
        bigint task_id FK
        bigint recovery_item_id FK
        datetime starts_at
        datetime ends_at
        varchar session_status
        datetime completed_at
        datetime created_at
        datetime updated_at
    }

    SIMULATION_SCENARIOS {
        bigint scenario_id PK
        bigint student_id FK
        bigint base_schedule_id FK
        bigint accepted_schedule_id FK,UK
        int base_schedule_version
        varchar scenario_name
        varchar scenario_type
        text description
        json changes_json
        json result_summary_json
        varchar scenario_status
        datetime created_at
        datetime accepted_at
    }

    SIMULATION_SESSIONS {
        bigint simulation_session_id PK
        bigint student_id FK
        bigint scenario_id FK
        bigint source_session_id FK
        bigint topic_id FK
        bigint task_id FK
        bigint recovery_item_id FK
        datetime proposed_start
        datetime proposed_end
        text change_reason
        datetime created_at
    }
```

Student ownership is maintained throughout the database.

Some direct student ownership relationships are omitted
from the diagram to improve readability. Composite
foreign keys and application-level authorization will
ensure that related records belong to the same student.

Optional foreign keys and exact database constraints
will be specified in the relational schema.

---

## 6. Entity Descriptions

### 6.1 Students

**Entity Name:** students

The students entity stores student account and profile
information.

| Attribute     | Description                      |
| ------------- | -------------------------------- |
| student_id    | Unique student identifier        |
| full_name     | Student's full name              |
| email         | Unique email address             |
| password_hash | Securely hashed account password |
| timezone      | Student's scheduling timezone    |
| created_at    | Account creation timestamp       |
| updated_at    | Last modification timestamp      |

**Primary Key:** student_id

**Unique Constraint:** email

Passwords must never be stored as plain text.

---

### 6.2 Subjects

**Entity Name:** subjects

Stores academic subjects created by each student.

Examples:

- Programming
- Database Management
- Computer Networks
- Data Structures and Algorithms
- Software Engineering

| Attribute    | Description                  |
| ------------ | ---------------------------- |
| subject_id   | Unique subject identifier    |
| student_id   | Owner of the subject         |
| subject_name | Name of the academic subject |
| description  | Optional subject description |
| created_at   | Record creation timestamp    |
| updated_at   | Last modification timestamp  |

**Primary Key:** subject_id

**Foreign Key:** student_id

**Relationship:** One student can maintain many subjects.

---

### 6.3 Topics

**Entity Name:** topics

Stores individual learning topics belonging to academic
subjects.

Each topic represents a potential vertex in the directed
prerequisite graph.

| Attribute         | Description                 |
| ----------------- | --------------------------- |
| topic_id          | Unique topic identifier     |
| student_id        | Owner of the topic          |
| subject_id        | Associated academic subject |
| topic_name        | Name of the learning topic  |
| description       | Optional topic description  |
| estimated_minutes | Estimated learning duration |
| created_at        | Record creation timestamp   |
| updated_at        | Last modification timestamp |

**Primary Key:** topic_id

**Foreign Keys:**

- student_id
- subject_id

**Relationship:** One subject can contain many topics.

---

### 6.4 Topic Prerequisites

**Entity Name:** topic_prerequisites

This entity represents the directed relationships
between learning topics.

Each record represents an edge in the directed graph.

| Attribute             | Description                            |
| --------------------- | -------------------------------------- |
| student_id            | Owner of the relationship              |
| prerequisite_topic_id | Topic that must be completed first     |
| dependent_topic_id    | Topic that depends on the prerequisite |
| created_at            | Relationship creation timestamp        |

**Composite Primary Key:**

- student_id
- prerequisite_topic_id
- dependent_topic_id

**Foreign Keys:**

- student_id
- prerequisite_topic_id
- dependent_topic_id

The direction of an edge is defined as:

Prerequisite Topic -> Dependent Topic

Example:

Java Fundamentals -> Arrays

This means Java Fundamentals must be completed before
studying Arrays.

#### Business Rules

- A topic cannot be its own prerequisite.
- Duplicate prerequisite relationships are prohibited.
- Related topics must belong to the same student.
- Circular prerequisite relationships are prohibited.
- A topic can have multiple prerequisites.
- A topic can be a prerequisite for multiple topics.
- Cross-subject prerequisites are permitted within the
  same student's academic data.

Cycle detection must be performed by the Java backend
before accepting a new prerequisite relationship.

---

### 6.5 Topic Progress

**Entity Name:** topic_progress

Maintains student learning progress and self-assessed
confidence for each topic.

| Attribute         | Description                            |
| ----------------- | -------------------------------------- |
| student_id        | Owner of the progress record           |
| topic_id          | Associated learning topic              |
| completion_status | Current learning status                |
| confidence_level  | Self-assessed confidence from 0 to 100 |
| completed_at      | Topic completion timestamp             |
| updated_at        | Last progress modification             |

**Composite Primary Key:**

- student_id
- topic_id

**Foreign Keys:**

- student_id
- topic_id

#### Completion Status Values

- NOT_STARTED
- IN_PROGRESS
- COMPLETED

A missing progress record is treated as NOT_STARTED.

A missing confidence value means confidence has not
yet been assessed.

Confidence is a self-assessment and must not be
interpreted as an independently verified skill level.

Topic progress supports all three innovative features.

---

### 6.6 Academic Tasks

**Entity Name:** academic_tasks

Stores assignments, examinations, revision activities
and other academic tasks.

| Attribute         | Description                        |
| ----------------- | ---------------------------------- |
| task_id           | Unique academic task identifier    |
| student_id        | Owner of the task                  |
| subject_id        | Associated subject                 |
| topic_id          | Optional associated learning topic |
| title             | Academic task title                |
| description       | Task description                   |
| task_type         | Category of academic activity      |
| deadline          | Task completion deadline           |
| priority_level    | User-defined priority level        |
| estimated_minutes | Estimated completion duration      |
| task_status       | Current task status                |
| completed_at      | Completion timestamp               |
| created_at        | Record creation timestamp          |
| updated_at        | Last modification timestamp        |

**Primary Key:** task_id

**Foreign Keys:**

- student_id
- subject_id
- topic_id

#### Task Type Values

- ASSIGNMENT
- EXAMINATION
- STUDY
- REVISION
- OTHER

#### Task Status Values

- PENDING
- IN_PROGRESS
- COMPLETED
- CANCELLED

#### Task Priority Levels

| Priority Value | Meaning  |
| -------------- | -------- |
| 1              | Critical |
| 2              | High     |
| 3              | Medium   |
| 4              | Low      |
| 5              | Very Low |

The user-defined priority contributes to the calculated
priority key used by the min-heap.

Deadline urgency and other agreed factors will also
be considered by the priority calculation algorithm.

An examination task represents study or preparation
activities related to an examination deadline.

---

### 6.7 Recovery Plans

**Entity Name:** recovery_plans

Stores learning debt recovery plans generated for
students.

| Attribute        | Description                     |
| ---------------- | ------------------------------- |
| recovery_plan_id | Unique recovery plan identifier |
| student_id       | Owner of the recovery plan      |
| plan_title       | Recovery plan title             |
| plan_status      | Current plan status             |
| generated_at     | Plan generation timestamp       |
| updated_at       | Last modification timestamp     |

**Primary Key:** recovery_plan_id

**Foreign Key:** student_id

#### Recovery Plan Status Values

- DRAFT
- ACTIVE
- COMPLETED
- ARCHIVED

One recovery plan can contain multiple recovery
activities.

---

### 6.8 Recovery Items

**Entity Name:** recovery_items

Stores individual revision activities recommended
by the Learning Debt Detector and Recovery Planner.

| Attribute         | Description                                 |
| ----------------- | ------------------------------------------- |
| recovery_item_id  | Unique recovery activity identifier         |
| student_id        | Owner of the recovery activity              |
| recovery_plan_id  | Associated recovery plan                    |
| topic_id          | Topic requiring revision                    |
| activity_title    | Recovery activity title                     |
| recommendation    | Suggested revision activity                 |
| debt_reason       | Explanation of the identified learning debt |
| priority_key      | Calculated recovery priority                |
| estimated_minutes | Estimated recovery duration                 |
| recovery_status   | Current recovery status                     |
| completed_at      | Completion timestamp                        |
| created_at        | Record creation timestamp                   |
| updated_at        | Last modification timestamp                 |

**Primary Key:** recovery_item_id

**Foreign Keys:**

- student_id
- recovery_plan_id
- topic_id

#### Recovery Status Values

- PENDING
- IN_PROGRESS
- COMPLETED
- CANCELLED

The priority key represents the calculated priority
at the time of generation or recalculation.

Smaller priority keys represent higher priority.

The custom Java min-heap will determine the processing
order of eligible recovery activities.

---

### 6.9 Study Availability

**Entity Name:** study_availability

Stores available study periods and preferred study
times for each student.

| Attribute       | Description                       |
| --------------- | --------------------------------- |
| availability_id | Unique availability identifier    |
| student_id      | Owner of the availability record  |
| available_date  | Date available for studying       |
| start_time      | Beginning of the available period |
| end_time        | End of the available period       |
| is_preferred    | Whether the period is preferred   |
| created_at      | Record creation timestamp         |
| updated_at      | Last modification timestamp       |

**Primary Key:** availability_id

**Foreign Key:** student_id

#### Business Rules

- Start time must be earlier than end time.
- Overlapping availability periods must be rejected.
- Multiple non-overlapping periods per day are allowed.
- Preferred periods should receive scheduling preference.
- Available study duration is calculated from the
  beginning and ending times.
- Periods crossing midnight must be divided into
  separate daily records.

---

### 6.10 Study Schedules

**Entity Name:** study_schedules

Stores generated and accepted academic study plans.

| Attribute       | Description                        |
| --------------- | ---------------------------------- |
| schedule_id     | Unique schedule identifier         |
| student_id      | Owner of the schedule              |
| schedule_name   | Name of the study schedule         |
| start_date      | First date covered by the schedule |
| end_date        | Last date covered by the schedule  |
| schedule_status | Current schedule status            |
| version         | Schedule revision number           |
| generated_at    | Schedule generation timestamp      |
| updated_at      | Last modification timestamp        |

**Primary Key:** schedule_id

**Foreign Key:** student_id

#### Schedule Status Values

- DRAFT
- ACTIVE
- ARCHIVED

Daily and weekly schedules are generated or displayed
using the corresponding date ranges.

A student may maintain historical and draft schedules.

The initial design permits one active study schedule
per student at a time.

The version attribute supports detection of changes
made after a simulation was created.

---

### 6.11 Study Sessions

**Entity Name:** study_sessions

Stores individual study activities assigned to
specific time periods.

| Attribute        | Description                     |
| ---------------- | ------------------------------- |
| session_id       | Unique study session identifier |
| student_id       | Owner of the session            |
| schedule_id      | Associated study schedule       |
| topic_id         | Optional learning topic         |
| task_id          | Optional academic task          |
| recovery_item_id | Optional recovery activity      |
| starts_at        | Scheduled beginning             |
| ends_at          | Scheduled ending                |
| session_status   | Current session status          |
| completed_at     | Completion timestamp            |
| created_at       | Record creation timestamp       |
| updated_at       | Last modification timestamp     |

**Primary Key:** session_id

**Foreign Keys:**

- student_id
- schedule_id
- topic_id
- task_id
- recovery_item_id

#### Session Status Values

- PLANNED
- COMPLETED
- MISSED
- CANCELLED

#### Business Rules

- Each session belongs to one schedule.
- Each session references exactly one learning topic,
  academic task or recovery activity.
- Session ending time must be later than starting time.
- Sessions must remain within the schedule date range.
- Planned sessions must not overlap.
- Planned sessions must respect study availability.
- Mandatory prerequisites must be respected.
- Sessions must belong to the same student as their
  associated schedule and activity.

Completing a study session does not automatically mean
that an entire topic has been mastered.

Topic completion must be updated according to the
agreed learning progress rules.

---

### 6.12 Simulation Scenarios

**Entity Name:** simulation_scenarios

Stores hypothetical study planning situations.

| Attribute             | Description                             |
| --------------------- | --------------------------------------- |
| scenario_id           | Unique simulation identifier            |
| student_id            | Owner of the simulation                 |
| base_schedule_id      | Original study schedule                 |
| accepted_schedule_id  | New schedule created upon acceptance    |
| base_schedule_version | Version of the original schedule        |
| scenario_name         | Scenario title                          |
| scenario_type         | Category of hypothetical change         |
| description           | Scenario description                    |
| changes_json          | Proposed changes used in the simulation |
| result_summary_json   | Simulation results and warnings         |
| scenario_status       | Current scenario status                 |
| created_at            | Scenario creation timestamp             |
| accepted_at           | Scenario acceptance timestamp           |

**Primary Key:** scenario_id

**Foreign Keys:**

- student_id
- base_schedule_id
- accepted_schedule_id

#### Scenario Type Values

- MISSED_SESSION
- REDUCED_AVAILABILITY
- INCREASED_AVAILABILITY
- DEADLINE_CHANGE
- COMBINED

#### Scenario Status Values

- DRAFT
- GENERATED
- ACCEPTED
- DISCARDED

#### Business Rules

- A scenario must reference an existing study schedule.
- Simulation must not modify the original schedule.
- Multiple scenarios can be generated from one schedule.
- A scenario may produce unscheduled activity warnings.
- The original schedule version must be checked before
  accepting the simulation.
- Current progress, prerequisites, deadlines and
  availability must be revalidated before acceptance.
- An accepted scenario creates a revised study schedule.
- The previous schedule is retained for historical
  comparison.
- Discarding a scenario must not modify academic data.

Hypothetical deadline and availability changes are
stored separately until explicitly approved.

JSON structures must follow documented validation
rules defined during API contract design.

---

### 6.13 Simulation Sessions

**Entity Name:** simulation_sessions

Stores alternative study sessions generated during
scenario simulation.

| Attribute             | Description                         |
| --------------------- | ----------------------------------- |
| simulation_session_id | Unique simulated session identifier |
| student_id            | Owner of the simulated session      |
| scenario_id           | Associated simulation scenario      |
| source_session_id     | Optional original study session     |
| topic_id              | Optional associated learning topic  |
| task_id               | Optional associated academic task   |
| recovery_item_id      | Optional recovery activity          |
| proposed_start        | Proposed beginning time             |
| proposed_end          | Proposed ending time                |
| change_reason         | Explanation of the schedule change  |
| created_at            | Record creation timestamp           |

**Primary Key:** simulation_session_id

**Foreign Keys:**

- student_id
- scenario_id
- source_session_id
- topic_id
- task_id
- recovery_item_id

#### Business Rules

- Each simulated session belongs to one scenario.
- A simulated session may reference an original session.
- Newly generated sessions may have no original session.
- Each simulated session references exactly one topic,
  academic task or recovery activity.
- Proposed times must satisfy scheduling constraints.
- Conflicting or unscheduled activities must be reported.
- Original sessions must remain unchanged during
  simulation.

---

## 7. Feature-Specific Entity Relationship Diagrams

### 7.1 Prerequisite-Aware Learning Route Generator

**Responsible Developer:** Methmal

```mermaid
erDiagram
    STUDENTS ||--o{ SUBJECTS : owns
    SUBJECTS ||--o{ TOPICS : contains
    TOPICS ||--o{ TOPIC_PREREQUISITES : prerequisite
    TOPICS ||--o{ TOPIC_PREREQUISITES : dependent
    TOPICS ||--o| TOPIC_PROGRESS : tracks
```

#### Primary Entities

- students
- subjects
- topics
- topic_prerequisites
- topic_progress

#### Database Processing

1. Retrieve the student's academic topics.
2. Retrieve prerequisite relationships.
3. Retrieve completion information.
4. Construct the directed graph in Java.
5. Validate the graph for circular dependencies.
6. Apply topological sorting.
7. Generate a recommended learning sequence.
8. Return results to the frontend.

---

### 7.2 Learning Debt Detector and Recovery Planner

**Responsible Developer:** Appu

```mermaid
erDiagram
    STUDENTS ||--o{ SUBJECTS : owns
    SUBJECTS ||--o{ TOPICS : contains
    SUBJECTS ||--o{ ACADEMIC_TASKS : includes
    TOPICS ||--o| TOPIC_PROGRESS : tracks
    TOPICS ||--o{ TOPIC_PREREQUISITES : prerequisite
    TOPICS ||--o{ TOPIC_PREREQUISITES : dependent
    STUDENTS ||--o{ RECOVERY_PLANS : creates
    RECOVERY_PLANS ||--o{ RECOVERY_ITEMS : contains
    TOPICS ||--o{ RECOVERY_ITEMS : requires_revision
```

#### Primary Entities

- academic_tasks
- recovery_plans
- recovery_items

#### Shared Entities

- students
- subjects
- topics
- topic_prerequisites
- topic_progress

#### Database Processing

1. Retrieve incomplete foundational topics.
2. Retrieve student confidence information.
3. Analyze prerequisite dependencies.
4. Retrieve academic deadlines and priorities.
5. Identify relevant learning debt.
6. Calculate recovery priorities.
7. Insert eligible recovery activities into a min-heap.
8. Generate a prioritized recovery plan.
9. Store the generated recovery activities.

---

### 7.3 What-If Study Route Simulator

**Responsible Developer:** Samarathunga

```mermaid
erDiagram
    STUDENTS ||--o{ STUDY_AVAILABILITY : defines
    STUDENTS ||--o{ STUDY_SCHEDULES : maintains
    STUDY_SCHEDULES ||--o{ STUDY_SESSIONS : contains

    STUDY_SCHEDULES ||--o{ SIMULATION_SCENARIOS : simulates
    STUDY_SCHEDULES o|--o| SIMULATION_SCENARIOS : accepted_schedule

    SIMULATION_SCENARIOS ||--o{ SIMULATION_SESSIONS : generates
    STUDY_SESSIONS o|--o{ SIMULATION_SESSIONS : original_session

    TOPICS o|--o{ STUDY_SESSIONS : schedules
    ACADEMIC_TASKS o|--o{ STUDY_SESSIONS : schedules
    RECOVERY_ITEMS o|--o{ STUDY_SESSIONS : schedules

    TOPICS o|--o{ SIMULATION_SESSIONS : simulates
    ACADEMIC_TASKS o|--o{ SIMULATION_SESSIONS : simulates
    RECOVERY_ITEMS o|--o{ SIMULATION_SESSIONS : simulates
```

#### Primary Entities

- study_availability
- study_schedules
- study_sessions
- simulation_scenarios
- simulation_sessions

#### Shared Entities

- students
- subjects
- topics
- topic_prerequisites
- topic_progress
- academic_tasks
- recovery_items

#### Database Processing

1. Retrieve the student's original study schedule.
2. Retrieve study availability.
3. Retrieve relevant tasks and deadlines.
4. Retrieve topic prerequisites and progress.
5. Create an independent scenario representation.
6. Apply hypothetical changes.
7. Recalculate the study schedule.
8. Store simulated sessions separately.
9. Compare original and simulated results.
10. Apply accepted changes in a database transaction.

---

## 8. Relationship Cardinalities

| Parent Entity        | Related Entity                     | Cardinality          |
| -------------------- | ---------------------------------- | -------------------- |
| students             | subjects                           | One-to-Many          |
| subjects             | topics                             | One-to-Many          |
| topics               | topics through topic_prerequisites | Many-to-Many         |
| topics               | topic_progress                     | One-to-Zero-or-One   |
| subjects             | academic_tasks                     | One-to-Many          |
| topics               | academic_tasks                     | Optional One-to-Many |
| students             | recovery_plans                     | One-to-Many          |
| recovery_plans       | recovery_items                     | One-to-Many          |
| topics               | recovery_items                     | One-to-Many          |
| students             | study_availability                 | One-to-Many          |
| students             | study_schedules                    | One-to-Many          |
| study_schedules      | study_sessions                     | One-to-Many          |
| study_schedules      | simulation_scenarios               | One-to-Many          |
| simulation_scenarios | simulation_sessions                | One-to-Many          |
| study_sessions       | simulation_sessions                | Optional One-to-Many |
| simulation_scenarios | accepted schedule                  | Optional One-to-One  |

The many-to-many prerequisite relationship is resolved
using the topic_prerequisites associative entity.

Additional optional activity relationships exist between
topics, academic tasks, recovery items and scheduled
or simulated sessions.

---

## 9. Directed Graph Representation

The relational database stores the vertices and edges
required to construct the directed graph.

### Vertices

Vertices are retrieved from the topics table.

### Edges

Edges are retrieved from the topic_prerequisites table.

### Example Topics

| Topic ID | Topic Name             |
| -------- | ---------------------- |
| 1        | Java Fundamentals      |
| 2        | Conditional Statements |
| 3        | Loops                  |
| 4        | Arrays                 |
| 5        | Data Structures        |
| 6        | Graph Algorithms       |

### Example Prerequisite Records

| Prerequisite Topic ID | Dependent Topic ID |
| --------------------- | ------------------ |
| 1                     | 2                  |
| 1                     | 3                  |
| 2                     | 4                  |
| 3                     | 4                  |
| 4                     | 5                  |
| 5                     | 6                  |

### Resulting Directed Graph

```mermaid
flowchart TD
    A[Java Fundamentals] --> B[Conditional Statements]
    A --> C[Loops]
    B --> D[Arrays]
    C --> D
    D --> E[Data Structures]
    E --> F[Graph Algorithms]
```

### Adjacency List Representation

```text
1 -> [2, 3]
2 -> [4]
3 -> [4]
4 -> [5]
5 -> [6]
6 -> []
```

### Example Valid Topological Order

```text
Java Fundamentals
Conditional Statements
Loops
Arrays
Data Structures
Graph Algorithms
```

More than one valid topological order may exist.

The database does not replace the graph implementation.

The directed graph and adjacency list will be
constructed and processed using custom Java classes.

---

## 10. Min-Heap Data Representation

Academic task priorities and generated recovery
priority keys provide the input for the custom
Java binary min-heap.

Example recovery priorities:

| Recovery Activity             | Priority Key |
| ----------------------------- | ------------ |
| Revise Java Fundamentals      | 5            |
| Revise Conditional Statements | 10           |
| Revise Loops                  | 15           |
| Practice Arrays               | 20           |
| Review Data Structures        | 25           |

Example min-heap:

```mermaid
flowchart TD
    A["5 - Java Fundamentals"]
    B["10 - Conditional Statements"]
    C["15 - Loops"]
    D["20 - Arrays"]
    E["25 - Data Structures"]

    A --> B
    A --> C
    B --> D
    B --> E
```

The activity with the smallest priority key is
available at the root of the min-heap.

Only activities satisfying applicable prerequisite
constraints may be selected for immediate scheduling.

The heap will be constructed in Java memory rather
than stored as a tree structure in the database.

SQL queries must not replace the required custom
min-heap implementation.

---

## 11. Database Ownership and Development Responsibilities

| Entity               | Responsible Developer |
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

Database ownership refers to development responsibility.

All developers can access shared academic data through
the agreed repositories and service interfaces.

Individual developers must not independently modify
the shared schema without team agreement.

---

## 12. Database Integrity Rules

### 12.1 Entity Integrity

- Every entity must have a primary key.
- Primary key values must be unique.
- Primary key values must not be null.
- Entity identifiers must remain stable.

### 12.2 Referential Integrity

- Foreign keys must reference existing records.
- Academic topics must belong to existing subjects.
- Prerequisite relationships must reference valid topics.
- Recovery items must reference valid recovery plans.
- Study sessions must reference valid schedules.
- Simulation sessions must reference valid scenarios.

### 12.3 Student Ownership Integrity

- All related records must belong to the same student.
- Cross-student prerequisite relationships are prohibited.
- Cross-student recovery activities are prohibited.
- Cross-student schedule references are prohibited.
- Student identity must be established by the backend.

Composite ownership keys will be used where required
to enforce these relationships in MariaDB.

Backend authorization remains mandatory even when
database-level constraints are present.

### 12.4 Domain Integrity

- Estimated durations must be positive.
- Confidence levels must be between 0 and 100.
- Task priority levels must be between 1 and 5.
- Session end times must follow start times.
- Status values must belong to permitted categories.
- Schedule end dates must not precede start dates.
- Student email addresses must be unique.

### 12.5 Graph Integrity

- Self-referencing prerequisites are prohibited.
- Duplicate prerequisite edges are prohibited.
- Circular prerequisite dependencies are prohibited.
- Graph edges must reference valid learning topics.

Graph cycle detection will be implemented in Java.

### 12.6 Simulation Integrity

- Original schedules remain unchanged during simulation.
- Simulation data is stored separately.
- Accepted scenarios must be revalidated.
- Scenario acceptance must use a database transaction.
- Concurrent schedule changes must be detected.
- Failed acceptance operations must be rolled back.

---

## 13. Database Normalization

The database is designed with normalization principles
in mind to reduce unnecessary duplication and improve
data consistency.

### First Normal Form (1NF)

- Each record is uniquely identifiable.
- Repeating groups are represented using related tables.
- Standard relational attributes contain individual values.

### Second Normal Form (2NF)

- Non-key attributes must depend on the complete
  primary key.
- Prerequisite relationships are stored separately
  from topic information.

### Third Normal Form (3NF)

- Subject information is stored separately from topics.
- Student information is stored separately from
  academic information.
- Recovery plan information is stored separately from
  individual recovery activities.
- Schedule information is stored separately from
  scheduled sessions.
- Simulation information is stored separately from
  alternative simulation sessions.

Student ownership columns are intentionally retained
where necessary for composite referential constraints.

JSON fields are reserved for variable simulation inputs
and result summaries, not core academic relationships.

The final relational schema will be reviewed for
normalization and integrity before implementation.

---

## 14. Proposed Database Indexing Strategy

| Table                | Proposed Indexed Attributes               |
| -------------------- | ----------------------------------------- |
| students             | email                                     |
| subjects             | student_id                                |
| topics               | student_id, subject_id                    |
| topic_prerequisites  | prerequisite_topic_id, dependent_topic_id |
| topic_progress       | student_id, completion_status             |
| academic_tasks       | student_id, deadline, task_status         |
| recovery_plans       | student_id, plan_status                   |
| recovery_items       | recovery_plan_id, priority_key            |
| study_availability   | student_id, available_date                |
| study_schedules      | student_id, schedule_status               |
| study_sessions       | schedule_id, starts_at                    |
| simulation_scenarios | base_schedule_id, scenario_status         |
| simulation_sessions  | scenario_id, proposed_start               |

The final index definitions will be determined during
relational schema design.

Database indexes support efficient record retrieval.

They do not replace the directed graph, topological
sorting or min-heap algorithm implementations.

---

## 15. Requirements Traceability

| Database Entities                                                   | Supported Requirements |
| ------------------------------------------------------------------- | ---------------------- |
| students                                                            | FR-001 to FR-005       |
| subjects, topics, topic_prerequisites, topic_progress               | FR-006 to FR-013       |
| academic_tasks                                                      | FR-014 to FR-021       |
| study_availability, study_schedules, study_sessions                 | FR-022 to FR-027       |
| topics, topic_prerequisites, topic_progress                         | FR-028 to FR-037       |
| recovery_plans, recovery_items, shared academic entities            | FR-038 to FR-047       |
| simulation_scenarios, simulation_sessions, shared schedule entities | FR-048 to FR-058       |
| Shared academic and scheduling entities                             | FR-059 to FR-065       |

Progress summaries, deadline warnings and learning
recommendations are calculated from the underlying
academic information.

Separate dashboard tables are not required initially.

---

## 16. Data Security Considerations

- Passwords must be securely hashed.
- Database credentials must not be committed to GitHub.
- All SQL queries must use parameterized statements.
- Student-specific records must be protected.
- Sensitive data must not appear in application logs.
- Database access must follow least-privilege principles.
- Destructive database operations must be controlled.
- Historical schedules must be preserved where required.
- Multi-record operations must use transactions.

---

## 17. Pending Database Design Decisions

The following technical details will be finalized
during the next system design activities:

- Exact MariaDB data types and field lengths.
- Nullable and mandatory attributes.
- Default attribute values.
- Auto-increment configurations.
- Composite foreign key definitions.
- Unique constraints.
- Check constraints.
- Foreign key deletion policies.
- Foreign key update policies.
- Database index definitions.
- Date and time storage conventions.
- Confidence assessment thresholds.
- Recovery priority calculation formula.
- Simulation JSON structures.
- Database transaction boundaries.
- Sample academic datasets.
- Database initialization and migration scripts.

---

## 18. Design Justification

The proposed relational database architecture supports
the academic information required by all three
innovative features.

The topics and topic_prerequisites entities provide
the vertices and directed edges necessary for graph
construction and topological sorting.

The topic_progress and academic_tasks entities provide
information required for learning debt identification
and task prioritization.

The recovery_plans and recovery_items entities provide
persistent storage for recommended revision activities.

The study_availability, study_schedules and
study_sessions entities support personalized academic
scheduling.

The simulation_scenarios and simulation_sessions entities
allow alternative study plans to be evaluated without
modifying the original schedule during simulation.

The shared database design supports independent
development while maintaining consistent academic data
across the integrated StudyRoute application.

---

## 19. Reference Documents

- Approved StudyRoute Coursework Proposal
- NIBM PDSA Coursework Assessment Announcement
- [System Architecture](system-architecture.md)
- [Functional Requirements](../requirements/functional-requirements.md)
- [Non-Functional Requirements](../requirements/non-functional-requirements.md)
- [Feature Allocation](../requirements/feature-allocation.md)
- [Project Scope](../requirements/project-scope.md)

---

<div align="center">

**StudyRoute — Shared Database Design**

Programming, Data Structures and Algorithms

Higher National Diploma in Software Engineering

National Institute of Business Management

</div>
