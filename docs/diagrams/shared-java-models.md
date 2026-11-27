# StudyRoute — Shared Java Models

> An Intelligent Study Planning and Learning Path Tool

## 1. Document Information

| Item                   | Details                                         |
| ---------------------- | ----------------------------------------------- |
| Project                | StudyRoute                                      |
| Institution            | National Institute of Business Management       |
| Programme              | Higher National Diploma in Software Engineering |
| Module                 | Programming, Data Structures and Algorithms     |
| Development Phase      | Phase 3 — Shared System Design                  |
| Document Version       | 1.0                                             |
| Document Status        | Draft for Team Review                           |
| Programming Language   | Java                                            |
| Java Target Version    | 25                                              |
| Backend Framework      | Spring Boot                                     |
| Data Access Technology | Spring JDBC                                     |

---

## 2. Introduction

This document defines the proposed Java domain models,
enumerations, data transfer objects and shared interfaces
required by the StudyRoute application.

The model architecture is derived from the approved
coursework proposal, functional requirements, entity
relationship diagram, relational database schema and
data dictionary.

The objective is to establish consistent Java data
representations across the three independently developed
innovative features.

---

## 3. Design Objectives

- Maintain consistent academic data representations.
- Prevent duplicate and incompatible model implementations.
- Support independent feature development.
- Maintain compatibility with the MariaDB database.
- Support object-oriented programming principles.
- Separate domain models from API request and response objects.
- Support reusable data structures and algorithms.
- Maintain clear feature ownership.
- Enable independent unit testing.
- Simplify feature integration.
- Protect sensitive student information.

---

## 4. Java Model Design Standards

### 4.1 Naming Conventions

| Component       | Naming Convention | Example         |
| --------------- | ----------------- | --------------- |
| Class           | PascalCase        | AcademicTask    |
| Interface       | PascalCase        | GraphOperations |
| Method          | camelCase         | generateRoute   |
| Attribute       | camelCase         | studentId       |
| Constant        | UPPER_SNAKE_CASE  | MAX_CONFIDENCE  |
| Enum Value      | UPPER_SNAKE_CASE  | IN_PROGRESS     |
| Package         | lowercase         | routegenerator  |
| Database Column | snake_case        | student_id      |

### 4.2 Data Type Standards

| Database Type    | Java Type                                      |
| ---------------- | ---------------------------------------------- |
| BIGINT           | long or Long                                   |
| INT              | int or Integer                                 |
| VARCHAR          | String                                         |
| TEXT             | String                                         |
| BOOLEAN          | boolean or Boolean                             |
| TINYINT UNSIGNED | int or Integer                                 |
| DATE             | LocalDate                                      |
| TIME             | LocalTime or dedicated boundary representation |
| DATETIME         | Instant at domain level                        |
| JSON             | Typed DTO or structured JSON representation    |

Nullable identifiers and numeric attributes must use
wrapper types such as Long and Integer.

Persisted mandatory identifiers may use primitive long.

Database-generated identifiers should not be supplied
by clients when creating new records.

### 4.3 Model Immutability

Java records or immutable classes are recommended for
simple domain data representations.

Business operations should create updated representations
rather than modifying shared objects unexpectedly.

Mutable classes may be used where appropriate for
custom data structures and algorithm implementations.

### 4.4 Persistence Architecture

StudyRoute uses Spring JDBC rather than an ORM framework.

Domain models do not require JPA entity annotations.

Repository classes will execute SQL queries and map
database records to Java domain objects.

Database operations must remain separate from
algorithm implementations.

---

## 5. Proposed Package Structure

```text
com.studyroute.backend/
├── auth/
├── common/
│   ├── model/
│   │   ├── Student.java
│   │   ├── Subject.java
│   │   ├── Topic.java
│   │   ├── TopicPrerequisite.java
│   │   ├── TopicProgress.java
│   │   ├── AcademicTask.java
│   │   ├── RecoveryPlan.java
│   │   ├── RecoveryItem.java
│   │   ├── StudyAvailability.java
│   │   ├── StudySchedule.java
│   │   ├── StudySession.java
│   │   └── enums/
│   ├── dto/
│   ├── contract/
│   ├── repository/
│   ├── service/
│   └── exception/
├── config/
└── features/
    ├── routegenerator/
    │   ├── controller/
    │   ├── service/
    │   ├── repository/
    │   ├── algorithm/
    │   ├── model/
    │   └── dto/
    ├── debtdetector/
    │   ├── controller/
    │   ├── service/
    │   ├── repository/
    │   ├── algorithm/
    │   ├── model/
    │   └── dto/
    └── whatifsimulator/
        ├── controller/
        ├── service/
        ├── repository/
        ├── algorithm/
        ├── model/
        └── dto/
```

Shared models will be maintained in common packages.

Feature-specific models will remain within their
respective feature packages.

---

## 6. Domain Model Overview

| Model              | Database Relation    | Responsible Developer |
| ------------------ | -------------------- | --------------------- |
| Student            | students             | Shared                |
| Subject            | subjects             | Methmal               |
| Topic              | topics               | Methmal               |
| TopicPrerequisite  | topic_prerequisites  | Methmal               |
| TopicProgress      | topic_progress       | Shared                |
| AcademicTask       | academic_tasks       | Appu                  |
| RecoveryPlan       | recovery_plans       | Appu                  |
| RecoveryItem       | recovery_items       | Appu                  |
| StudyAvailability  | study_availability   | Samarathunga          |
| StudySchedule      | study_schedules      | Samarathunga          |
| StudySession       | study_sessions       | Samarathunga          |
| SimulationScenario | simulation_scenarios | Samarathunga          |
| SimulationSession  | simulation_sessions  | Samarathunga          |

Model ownership indicates implementation responsibility.

Shared models may be accessed by all authorized
feature services through agreed interfaces.

---

## 7. Java Class Relationship Diagram

```mermaid
classDiagram
    Student "1" --> "0..*" Subject
    Subject "1" --> "0..*" Topic
    Topic "1" --> "0..1" TopicProgress

    Topic "1" --> "0..*" TopicPrerequisite : prerequisite
    Topic "1" --> "0..*" TopicPrerequisite : dependent

    Subject "1" --> "0..*" AcademicTask
    Topic "0..1" --> "0..*" AcademicTask

    Student "1" --> "0..*" RecoveryPlan
    RecoveryPlan "1" --> "0..*" RecoveryItem
    Topic "1" --> "0..*" RecoveryItem

    Student "1" --> "0..*" StudyAvailability
    Student "1" --> "0..*" StudySchedule
    StudySchedule "1" --> "0..*" StudySession

    Topic "0..1" --> "0..*" StudySession
    AcademicTask "0..1" --> "0..*" StudySession
    RecoveryItem "0..1" --> "0..*" StudySession

    StudySchedule "1" --> "0..*" SimulationScenario
    SimulationScenario "1" --> "0..*" SimulationSession
    StudySession "0..1" --> "0..*" SimulationSession

    Topic "0..1" --> "0..*" SimulationSession
    AcademicTask "0..1" --> "0..*" SimulationSession
    RecoveryItem "0..1" --> "0..*" SimulationSession

    class Student {
        long studentId
        String fullName
        String email
        String timezone
    }

    class Subject {
        long subjectId
        long studentId
        String subjectName
    }

    class Topic {
        long topicId
        long subjectId
        String topicName
        int estimatedMinutes
    }

    class TopicPrerequisite {
        long studentId
        long prerequisiteTopicId
        long dependentTopicId
    }

    class TopicProgress {
        long topicId
        CompletionStatus completionStatus
        Integer confidenceLevel
    }

    class AcademicTask {
        long taskId
        String title
        TaskType taskType
        Instant deadline
        int priorityLevel
        int estimatedMinutes
    }

    class RecoveryPlan {
        long recoveryPlanId
        String planTitle
        RecoveryPlanStatus planStatus
    }

    class RecoveryItem {
        long recoveryItemId
        long topicId
        int priorityKey
        int estimatedMinutes
    }

    class StudyAvailability {
        long availabilityId
        LocalDate availableDate
        int startMinute
        int endMinute
        boolean preferred
    }

    class StudySchedule {
        long scheduleId
        LocalDate startDate
        LocalDate endDate
        ScheduleStatus scheduleStatus
        int version
    }

    class StudySession {
        long sessionId
        long scheduleId
        Instant startsAt
        Instant endsAt
        SessionStatus sessionStatus
    }

    class SimulationScenario {
        long scenarioId
        long baseScheduleId
        int baseScheduleVersion
        ScenarioType scenarioType
        ScenarioStatus scenarioStatus
    }

    class SimulationSession {
        long simulationSessionId
        long scenarioId
        Instant proposedStart
        Instant proposedEnd
    }
```

This diagram represents conceptual domain relationships.

Java models may reference related objects using
identifiers instead of nested object collections.

The complete field definitions appear below.

---

## 8. Shared Academic Models

The following Java record definitions are proposed
design specifications.

They are illustrative declarations, not yet implemented
or compiled application source files.

Each public record will occupy its own Java source file.

Required imports and validation constructors will
be added during implementation.

### 8.1 Student

Package:

com.studyroute.backend.common.model

```java
public record Student(
    long studentId,
    String fullName,
    String email,
    String timezone,
    Instant createdAt,
    Instant updatedAt
) {}
```

Responsibilities:

- Represent authenticated student profile information.
- Maintain the student's unique identifier.
- Provide the student's timezone for scheduling.
- Support student-specific academic information.

The password_hash database column is deliberately
excluded from the shared Student model.

Credential information will be maintained privately
within the authentication module.

Password hashes must not be included in API responses
or diagnostic logs.

---

### 8.2 Subject

Responsible Developer: Methmal

```java
public record Subject(
    long subjectId,
    long studentId,
    String subjectName,
    String description,
    Instant createdAt,
    Instant updatedAt
) {}
```

Responsibilities:

- Represent academic subjects.
- Associate subjects with their owners.
- Organize learning topics and academic tasks.

Validation:

- Subject name must not be empty.
- Subject must belong to an authorized student.
- Subject names must be unique per student.

---

### 8.3 Topic

Responsible Developer: Methmal

```java
public record Topic(
    long topicId,
    long studentId,
    long subjectId,
    String topicName,
    String description,
    int estimatedMinutes,
    Instant createdAt,
    Instant updatedAt
) {}
```

Responsibilities:

- Represent individual learning topics.
- Provide vertices for the directed graph.
- Maintain estimated learning duration.
- Support learning route generation and debt analysis.

Validation:

- Estimated minutes must be positive.
- Topic must belong to a valid subject.
- Topic and subject must have the same student owner.

---

### 8.4 TopicPrerequisite

Responsible Developer: Methmal

```java
public record TopicPrerequisite(
    long studentId,
    long prerequisiteTopicId,
    long dependentTopicId,
    Instant createdAt
) {}
```

Responsibilities:

- Represent a directed prerequisite edge.
- Define the mandatory order between learning topics.
- Provide input for graph construction.

Edge direction:

```text
prerequisiteTopicId -> dependentTopicId
```

Validation:

- Both topics must exist.
- Both topics must belong to the same student.
- Self-referencing edges are prohibited.
- Duplicate edges are prohibited.
- Circular dependencies are prohibited.

---

### 8.5 TopicProgress

Ownership: Shared

```java
public record TopicProgress(
    long studentId,
    long topicId,
    CompletionStatus completionStatus,
    Integer confidenceLevel,
    Instant completedAt,
    Instant updatedAt
) {}
```

Responsibilities:

- Record learning completion status.
- Record self-assessed confidence.
- Support identification of completed prerequisites.
- Support learning debt detection.
- Support academic progress summaries.

Validation:

- Confidence must be between 0 and 100 when provided.
- Null confidence means not assessed.
- Missing progress records represent NOT_STARTED.
- Completed topics require a completion timestamp.

---

## 9. Academic Task and Recovery Models

### 9.1 AcademicTask

Responsible Developer: Appu

```java
public record AcademicTask(
    long taskId,
    long studentId,
    long subjectId,
    Long topicId,
    String title,
    String description,
    TaskType taskType,
    Instant deadline,
    int priorityLevel,
    int estimatedMinutes,
    TaskStatus taskStatus,
    Instant completedAt,
    Instant createdAt,
    Instant updatedAt
) {}
```

Responsibilities:

- Represent assignments and examinations.
- Maintain academic deadlines.
- Maintain estimated task durations.
- Record user-defined priorities.
- Support heap-based task prioritization.
- Provide task information for schedule generation.

Validation:

- Priority must be between 1 and 5.
- Estimated duration must be positive.
- Assignment and examination deadlines are mandatory.
- Other task types may have no deadline.
- Topic association is optional.
- Related records must belong to the same student.

---

### 9.2 RecoveryPlan

Responsible Developer: Appu

```java
public record RecoveryPlan(
    long recoveryPlanId,
    long studentId,
    String planTitle,
    RecoveryPlanStatus planStatus,
    Instant generatedAt,
    Instant updatedAt
) {}
```

Responsibilities:

- Represent a generated learning debt recovery plan.
- Maintain recovery plan ownership and status.
- Support recovery plan activation and completion.

---

### 9.3 RecoveryItem

Responsible Developer: Appu

```java
public record RecoveryItem(
    long recoveryItemId,
    long studentId,
    long recoveryPlanId,
    long topicId,
    String activityTitle,
    String recommendation,
    String debtReason,
    int priorityKey,
    int estimatedMinutes,
    RecoveryItemStatus recoveryStatus,
    Instant completedAt,
    Instant createdAt,
    Instant updatedAt
) {}
```

Responsibilities:

- Represent an individual revision activity.
- Explain the identified learning debt.
- Maintain the calculated priority key.
- Provide input to the custom binary min-heap.
- Provide recovery activities for study scheduling.

Validation:

- Estimated duration must be positive.
- Related academic records must belong to the same student.
- Priority keys must be calculated by the backend.
- Mandatory prerequisites must be respected.

A smaller priority key represents a higher priority.

The exact priority formula will be defined during
algorithm design.

---

## 10. Study Scheduling Models

### 10.1 StudyAvailability

Responsible Developer: Samarathunga

```java
public record StudyAvailability(
    long availabilityId,
    long studentId,
    LocalDate availableDate,
    int startMinute,
    int endMinute,
    boolean preferred,
    Instant createdAt,
    Instant updatedAt
) {
    public int availableMinutes() {
        return endMinute - startMinute;
    }
}
```

Responsibilities:

- Represent available daily study intervals.
- Identify preferred study periods.
- Calculate available study duration.

Minute representation:

| Time       | Minute Value |
| ---------- | ------------ |
| 00:00      | 0            |
| 06:00      | 360          |
| 12:00      | 720          |
| 18:00      | 1080         |
| 23:59      | 1439         |
| End of day | 1440         |

Validation:

- Start minute must be between 0 and 1439.
- End minute must be between 1 and 1440.
- Start minute must be smaller than end minute.
- Availability intervals must not overlap.

The domain model uses minutes from midnight to
represent the 24:00 end-of-day boundary safely.

The MariaDB TIME columns defined in the data dictionary
remain unchanged at this design stage.

The repository must explicitly convert between SQL
TIME values and integer minute boundaries.

Driver compatibility must be tested during Phase 4.

---

### 10.2 StudySchedule

Responsible Developer: Samarathunga

```java
public record StudySchedule(
    long scheduleId,
    long studentId,
    String scheduleName,
    LocalDate startDate,
    LocalDate endDate,
    ScheduleStatus scheduleStatus,
    int version,
    Instant generatedAt,
    Instant updatedAt
) {}
```

Responsibilities:

- Represent a generated study schedule.
- Maintain the schedule date range.
- Distinguish active, draft and archived schedules.
- Maintain schedule version information.

Validation:

- End date must not precede start date.
- Version must be at least 1.
- Only one active schedule is permitted per student.
- Archived schedules must be protected from normal editing.

---

### 10.3 StudySession

Responsible Developer: Samarathunga

```java
public record StudySession(
    long sessionId,
    long studentId,
    long scheduleId,
    Long topicId,
    Long taskId,
    Long recoveryItemId,
    Instant startsAt,
    Instant endsAt,
    SessionStatus sessionStatus,
    Instant completedAt,
    Instant createdAt,
    Instant updatedAt
) {
    public long durationMinutes() {
        return Duration.between(
            startsAt,
            endsAt
        ).toMinutes();
    }
}
```

Responsibilities:

- Represent an individual scheduled learning activity.
- Maintain study session beginning and ending times.
- Record session completion status.
- Support missed-session simulation.

Validation:

- Exactly one activity identifier must be provided.
- Ending timestamp must follow starting timestamp.
- Sessions must not overlap within the active schedule.
- Sessions must respect study availability.
- Sessions must satisfy applicable prerequisite constraints.

Completing a session must not automatically mark an
entire topic as completed unless the agreed progress
rules explicitly permit that operation.

---

## 11. Feature-Specific Simulation Models

Package:

com.studyroute.backend.features.whatifsimulator.model

### 11.1 SimulationScenario

Responsible Developer: Samarathunga

```java
public record SimulationScenario(
    long scenarioId,
    long studentId,
    long baseScheduleId,
    Long acceptedScheduleId,
    int baseScheduleVersion,
    String scenarioName,
    ScenarioType scenarioType,
    String description,
    String changesJson,
    String resultSummaryJson,
    ScenarioStatus scenarioStatus,
    Instant createdAt,
    Instant acceptedAt
) {}
```

Responsibilities:

- Represent hypothetical academic planning changes.
- Reference the original study schedule.
- Maintain original schedule version information.
- Store simulation inputs and result summaries.
- Record scenario acceptance or rejection.

The JSON string fields represent persisted information.

Simulation services must convert the persisted values
into validated typed objects before algorithm execution.

Raw JSON must not be treated as trusted input.

---

### 11.2 SimulationSession

Responsible Developer: Samarathunga

```java
public record SimulationSession(
    long simulationSessionId,
    long studentId,
    long scenarioId,
    Long sourceSessionId,
    Long topicId,
    Long taskId,
    Long recoveryItemId,
    Instant proposedStart,
    Instant proposedEnd,
    String changeReason,
    Instant createdAt
) {}
```

Responsibilities:

- Represent an alternative study session.
- Associate proposed sessions with a simulation.
- Maintain references to original sessions where applicable.
- Preserve original study schedule information.
- Explain the reasons for schedule changes.

Validation:

- Proposed ending time must follow starting time.
- Exactly one activity reference must be provided.
- An optional source session must belong to the
  scenario's original schedule.
- Related records must belong to the same student.

---

## 12. Java Enumerations

The following enumerations standardize application
status values and categories.

Shared enumerations will be maintained under:

com.studyroute.backend.common.model.enums

Simulation-only enumerations may remain within the
simulation module.

### 12.1 CompletionStatus

```java
public enum CompletionStatus {
    NOT_STARTED,
    IN_PROGRESS,
    COMPLETED
}
```

### 12.2 TaskType

```java
public enum TaskType {
    ASSIGNMENT,
    EXAMINATION,
    STUDY,
    REVISION,
    OTHER
}
```

### 12.3 TaskStatus

```java
public enum TaskStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED
}
```

### 12.4 RecoveryPlanStatus

```java
public enum RecoveryPlanStatus {
    DRAFT,
    ACTIVE,
    COMPLETED,
    ARCHIVED
}
```

### 12.5 RecoveryItemStatus

```java
public enum RecoveryItemStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED
}
```

### 12.6 ScheduleStatus

```java
public enum ScheduleStatus {
    DRAFT,
    ACTIVE,
    ARCHIVED
}
```

### 12.7 SessionStatus

```java
public enum SessionStatus {
    PLANNED,
    COMPLETED,
    MISSED,
    CANCELLED
}
```

### 12.8 ScenarioType

```java
public enum ScenarioType {
    MISSED_SESSION,
    REDUCED_AVAILABILITY,
    INCREASED_AVAILABILITY,
    DEADLINE_CHANGE,
    COMBINED
}
```

### 12.9 ScenarioStatus

```java
public enum ScenarioStatus {
    DRAFT,
    GENERATED,
    ACCEPTED,
    DISCARDED
}
```

Database status fields must store enumeration names
rather than their ordinal positions.

---

## 13. Shared Algorithm Contracts

Reusable interfaces will allow features to use
common algorithms without duplicating implementations.

The exact method signatures will be finalized
during detailed algorithm design.

### 13.1 Graph Operations Contract

Responsible Developer: Methmal

Proposed operations:

- Build a graph from topics and prerequisites.
- Return direct prerequisite topics.
- Return direct dependent topics.
- Return reachable prerequisite topics.
- Return reachable dependent topics.
- Detect circular dependencies.
- Generate a topological learning order.
- Identify currently eligible topics.

Proposed interface:

```java
public interface GraphOperations {

    List<Long> getPrerequisites(long topicId);

    List<Long> getDependents(long topicId);

    Set<Long> getAllPrerequisites(long topicId);

    Set<Long> getAffectedTopics(long topicId);

    boolean hasCycle();

    List<Long> topologicalOrder();
}
```

Graph construction must include isolated vertices.

An invalid cyclic graph must produce a meaningful
validation result or a documented exception.

The graph must represent a single student's
authorized academic data.

Graph instances must not be shared as mutable global
state across students or concurrent requests.

### 13.2 Priority Queue Contract

Responsible Developer: Appu

Proposed interface:

```java
public interface MinPriorityQueue<T> {

    void insert(T item);

    T extractMin();

    T peek();

    int size();

    boolean isEmpty();
}
```

The implementation will use a custom array-based
binary min-heap.

A comparator or equivalent priority comparison
mechanism will define the element ordering.

The empty-heap behavior and tie-breaking rules
must be documented before implementation.

The implementation must not delegate its core heap
operations to Java's built-in PriorityQueue.

### 13.3 Scheduling Contract

Responsible Developer: Samarathunga

Proposed operations:

- Generate a schedule from available study periods.
- Select prerequisite-eligible activities.
- Respect task priorities and deadlines.
- Recalculate schedules after hypothetical changes.
- Identify scheduling conflicts.
- Return unscheduled activities.
- Compare original and alternative schedules.

Proposed interface:

```java
public interface SchedulingOperations {

    ScheduleResult generateSchedule(
        SchedulingInput input
    );
}
```

SchedulingInput and ScheduleResult are proposed typed
objects that will be specified during algorithm design.

The scheduling engine must operate on supplied
academic data without directly modifying the database.

---

## 14. Feature-Specific Algorithm Models

### 14.1 Route Generator Models

Responsible Developer: Methmal

| Proposed Class    | Purpose                            |
| ----------------- | ---------------------------------- |
| DirectedGraph     | Store vertices and directed edges  |
| AdjacencyList     | Represent topic dependencies       |
| TopologicalSorter | Generate valid learning sequences  |
| CycleDetector     | Detect circular prerequisites      |
| RouteResult       | Return generated learning pathways |
| BlockedTopic      | Explain unsatisfied prerequisites  |

### 14.2 Debt Detector Models

Responsible Developer: Appu

| Proposed Class      | Purpose                                    |
| ------------------- | ------------------------------------------ |
| BinaryMinHeap       | Maintain priority-based elements           |
| PriorityCalculator  | Calculate recovery priority                |
| DebtAssessment      | Represent detected learning debt           |
| DependencyImpact    | Represent affected learning topics         |
| PrioritizedActivity | Represent an activity and its priority key |
| RecoveryResult      | Return recommended recovery activities     |

### 14.3 What-If Simulator Models

Responsible Developer: Samarathunga

| Proposed Class     | Purpose                                     |
| ------------------ | ------------------------------------------- |
| SchedulingInput    | Represent scheduling inputs and constraints |
| SchedulingEngine   | Generate feasible study schedules           |
| ScenarioChanges    | Represent hypothetical modifications        |
| ScenarioState      | Maintain independent simulation state       |
| ScheduleResult     | Return sessions and unscheduled activities  |
| ScenarioComparison | Compare original and alternative results    |

These classes are proposed design components.

Their final names, attributes and responsibilities
will be reviewed during detailed algorithm design.

---

## 15. Data Transfer Object Architecture

Domain models must remain separate from public
REST API request and response objects.

### 15.1 Request DTOs

Request DTOs contain user-supplied inputs.

Examples:

- RegisterStudentRequest
- LoginRequest
- CreateSubjectRequest
- CreateTopicRequest
- CreatePrerequisiteRequest
- UpdateProgressRequest
- CreateAcademicTaskRequest
- GenerateRecoveryPlanRequest
- GenerateScheduleRequest
- CreateSimulationRequest

### Example CreateTopicRequest

```java
public record CreateTopicRequest(
    String topicName,
    String description,
    Integer estimatedMinutes
) {}
```

The subject identifier may be provided through the
agreed REST API route.

The student identifier must be obtained from the
authenticated user rather than trusted client input.

Required fields will receive explicit validation
annotations during implementation.

### 15.2 Response DTOs

Response DTOs contain information returned to the
frontend.

Examples:

- StudentProfileResponse
- SubjectResponse
- TopicResponse
- LearningRouteResponse
- LearningDebtResponse
- RecoveryPlanResponse
- StudyScheduleResponse
- SimulationResultResponse
- ProgressSummaryResponse

### Example TopicResponse

```java
public record TopicResponse(
    long topicId,
    long subjectId,
    String topicName,
    String description,
    int estimatedMinutes,
    CompletionStatus completionStatus,
    Integer confidenceLevel
) {}
```

The response combines information from the topic
and topic progress models.

The exact JSON contracts will be finalized during
REST API design.

---

## 16. Model and DTO Processing Flow

```mermaid
flowchart TD
    UI[Frontend]
    REQ[Request DTO]
    CONTROLLER[REST Controller]
    SERVICE[Feature Service]
    MODEL[Domain Models]
    ALGORITHM[Algorithm Components]
    REPOSITORY[Repository]
    DB[(MariaDB)]
    RESULT[Algorithm Result]
    RESPONSE[Response DTO]

    UI --> REQ
    REQ --> CONTROLLER
    CONTROLLER --> SERVICE

    SERVICE --> REPOSITORY
    REPOSITORY <--> DB
    REPOSITORY --> MODEL
    MODEL --> SERVICE

    SERVICE --> ALGORITHM
    ALGORITHM --> RESULT
    RESULT --> SERVICE
    SERVICE --> RESPONSE
    RESPONSE --> UI
```

The algorithm layer processes Java objects.

It must not directly process HTTP requests or
execute database queries.

---

## 17. Repository Mapping Standards

Repository classes are responsible for converting
database records into Java models.

Example mapping:

| MariaDB Column    | Java Field       |
| ----------------- | ---------------- |
| topic_id          | topicId          |
| student_id        | studentId        |
| subject_id        | subjectId        |
| topic_name        | topicName        |
| description       | description      |
| estimated_minutes | estimatedMinutes |
| created_at        | createdAt        |
| updated_at        | updatedAt        |

Spring JDBC RowMapper implementations may be used
for consistent domain object construction.

Repository methods must:

- Use parameterized SQL statements.
- Maintain student ownership conditions.
- Handle nullable values correctly.
- Convert database status values into Java enums.
- Convert UTC database timestamps into Instant values.
- Return meaningful results for missing records.
- Participate in service-level transactions.

---

## 18. Shared Data Access Contracts

The following operations are proposed for shared
academic data retrieval.

| Contract               | Responsibility                           |
| ---------------------- | ---------------------------------------- |
| SubjectReader          | Retrieve authorized subjects             |
| TopicReader            | Retrieve authorized learning topics      |
| PrerequisiteReader     | Retrieve directed prerequisite edges     |
| ProgressReader         | Retrieve topic completion and confidence |
| AcademicTaskReader     | Retrieve tasks and deadlines             |
| RecoveryActivityReader | Retrieve generated revision activities   |
| AvailabilityReader     | Retrieve available study periods         |
| ScheduleReader         | Retrieve study schedules and sessions    |

Example interface:

```java
public interface TopicReader {

    List<Topic> findByStudentId(
        long studentId
    );

    Optional<Topic> findById(
        long studentId,
        long topicId
    );
}
```

These interfaces describe internal application
operations.

They do not replace authentication or authorization.

Feature services must receive student identity
from the authenticated application context.

Shared modifications must pass through the
responsible feature service and its validation rules.

---

## 19. Date and Time Standards

### Absolute Timestamps

The following values will use Java Instant:

- Academic deadlines
- Study session starting timestamps
- Study session ending timestamps
- Completion timestamps
- Creation timestamps
- Modification timestamps
- Simulation timestamps

MariaDB DATETIME fields use the agreed UTC convention.

### Local Calendar Values

The following values use LocalDate:

- Availability dates
- Schedule start dates
- Schedule end dates

Availability boundaries use minutes from midnight.

The student's timezone is represented by a validated
IANA timezone identifier.

The initial default timezone is Asia/Colombo.

UTC timestamps must be converted to student-local
time before applying local calendar constraints.

---

## 20. Domain Validation Standards

| Model              | Required Validation                          |
| ------------------ | -------------------------------------------- |
| Student            | Valid profile information and timezone       |
| Subject            | Non-empty name and valid ownership           |
| Topic              | Positive duration and valid subject          |
| TopicPrerequisite  | Valid endpoints and no circular dependency   |
| TopicProgress      | Valid status and confidence range            |
| AcademicTask       | Valid priority, duration and deadline rules  |
| RecoveryPlan       | Valid plan status and ownership              |
| RecoveryItem       | Valid topic, plan and duration               |
| StudyAvailability  | Valid non-overlapping interval               |
| StudySchedule      | Valid dates and version                      |
| StudySession       | Valid activity reference and time range      |
| SimulationScenario | Valid base schedule and scenario status      |
| SimulationSession  | Valid proposed times and activity references |

Validation responsibilities are divided between:

1. Request DTO validation.
2. Domain invariant validation.
3. Service-level business validation.
4. Database integrity constraints.

Complex rules requiring access to multiple records
must be validated by feature services.

---

## 21. Exception Architecture

Proposed application exceptions include:

| Exception                   | Purpose                         |
| --------------------------- | ------------------------------- |
| ResourceNotFoundException   | Requested record does not exist |
| InvalidInputException       | Invalid request or model data   |
| DuplicateResourceException  | Duplicate academic resource     |
| CircularDependencyException | Invalid prerequisite cycle      |
| AccessDeniedException       | Unauthorized resource access    |
| ScheduleConflictException   | Invalid scheduling operation    |
| StaleSimulationException    | Original schedule has changed   |

A centralized exception-handling mechanism will
convert application exceptions into consistent
REST API error responses.

Sensitive internal information must not appear
in public error messages.

Exception class names must be coordinated with
the selected authentication framework to avoid
ambiguous imports or naming conflicts.

---

## 22. Individual Development Responsibilities

### Methmal

Primary model responsibilities:

- Subject
- Topic
- TopicPrerequisite
- Directed graph models
- Topological sorting models
- Learning route results
- Graph operations contract

### Appu

Primary model responsibilities:

- AcademicTask
- RecoveryPlan
- RecoveryItem
- Binary min-heap models
- Priority calculation models
- Learning debt assessment models
- Recovery plan results
- Min-priority queue contract

### Samarathunga

Primary model responsibilities:

- StudyAvailability
- StudySchedule
- StudySession
- SimulationScenario
- SimulationSession
- Scenario state models
- Scheduling input and result models
- Scheduling operations contract

### Shared Responsibilities

- Student
- TopicProgress
- Common API response conventions
- Authentication-related contracts
- Shared data access interfaces
- Common validation standards

Exact shared-component ownership must be agreed
upon before Phase 4 implementation.

Each developer remains responsible for the complete
implementation and testing of their innovative feature.

---

## 23. Model Security Standards

- Shared Student models must not expose password hashes.
- Authentication credentials must remain private.
- Student identifiers must not be trusted solely because
  they were supplied by the frontend.
- All academic operations must enforce ownership.
- Domain models must not expose database credentials.
- Sensitive objects must not be written into logs.
- API responses must use approved response DTOs.
- Simulation inputs must be validated before processing.
- Shared mutable algorithm state must not expose data
  between different students or requests.

---

## 24. Model Testing Strategy

| Test ID | Test Scenario                                    | Expected Result              |
| ------- | ------------------------------------------------ | ---------------------------- |
| MT-001  | Create valid topic                               | Accepted                     |
| MT-002  | Create topic with negative duration              | Rejected                     |
| MT-003  | Create invalid progress confidence               | Rejected                     |
| MT-004  | Create self-referencing prerequisite             | Rejected                     |
| MT-005  | Create circular dependency                       | Rejected by graph validation |
| MT-006  | Create task with invalid priority                | Rejected                     |
| MT-007  | Create assignment without deadline               | Rejected                     |
| MT-008  | Create invalid study interval                    | Rejected                     |
| MT-009  | Calculate 18:00 to 20:00 availability            | 120 minutes                  |
| MT-010  | Create session without activity reference        | Rejected                     |
| MT-011  | Create session with multiple activity references | Rejected                     |
| MT-012  | Create schedule with invalid date range          | Rejected                     |
| MT-013  | Accept outdated simulation                       | Rejected                     |
| MT-014  | Map nullable confidence from database            | Remains null                 |
| MT-015  | Serialize student profile response               | No password hash             |
| MT-016  | Retrieve another student's private data          | Rejected                     |
| MT-017  | Simulate changes to copied academic data         | Original unchanged           |
| MT-018  | Process equal heap priority values               | Deterministic order          |

These tests describe planned validation behavior.

Actual test implementations and results will be
prepared during subsequent development phases.

---

## 25. Requirements Traceability

| Java Component                                   | Supported Requirements |
| ------------------------------------------------ | ---------------------- |
| Student and authentication DTOs                  | FR-001 to FR-005       |
| Subject, Topic, TopicPrerequisite, TopicProgress | FR-006 to FR-013       |
| AcademicTask                                     | FR-014 to FR-021       |
| StudyAvailability, StudySchedule, StudySession   | FR-022 to FR-027       |
| Graph models and route results                   | FR-028 to FR-037       |
| RecoveryPlan, RecoveryItem and debt models       | FR-038 to FR-047       |
| SimulationScenario and SimulationSession         | FR-048 to FR-058       |
| Shared academic and progress models              | FR-059 to FR-065       |

---

## 26. Design Verification Checklist

- [ ] All 13 database entities have domain representations.
- [ ] Model attributes match the data dictionary.
- [ ] Nullable attributes use appropriate Java types.
- [ ] Enumeration values match database status definitions.
- [ ] Sensitive credentials remain outside shared models.
- [ ] Graph operations have documented contracts.
- [ ] Min-heap operations have documented contracts.
- [ ] Scheduling inputs and outputs are defined.
- [ ] Request and response DTOs are separated.
- [ ] Shared models have agreed ownership.
- [ ] Repository mappings are documented.
- [ ] UTC and local-time conversions are consistent.
- [ ] Midnight availability handling has been tested.
- [ ] All developers have reviewed the proposed models.

---

## 27. Pending Design Decisions

The following items must be finalized before
implementing the complete model architecture:

- Exact REST API request and response DTOs.
- Final graph construction contract.
- Detailed graph algorithm result objects.
- Empty-heap behavior.
- Priority calculation formula.
- Priority tie-breaking rules.
- Confidence assessment thresholds.
- Scheduling input and result specifications.
- Simulation JSON structures.
- Scheduling conflict representation.
- Authentication mechanism.
- Shared repository and service ownership.
- MariaDB and JDBC mapping verification.
- Team review and approval.

---

## 28. Design Justification

The proposed Java model architecture establishes
a consistent academic data representation across
all three StudyRoute innovative features.

Shared models reduce duplicate implementations
and simplify communication between feature services.

Separate request and response DTOs protect domain
information and provide stable frontend-backend
communication contracts.

Custom graph and binary min-heap interfaces support
reusable algorithm implementations while maintaining
clear individual development responsibilities.

Separating domain models, repositories, services
and algorithms improves maintainability, testability
and system integration.

---

## 29. Reference Documents

- Approved StudyRoute Coursework Proposal
- NIBM PDSA Coursework Assessment Announcement
- [System Architecture](system-architecture.md)
- [Entity Relationship Diagram](entity-relationship-diagram.md)
- [Relational Database Schema](relational-database-schema.md)
- [Data Dictionary](data-dictionary.md)
- [Functional Requirements](../requirements/functional-requirements.md)
- [Non-Functional Requirements](../requirements/non-functional-requirements.md)
- [Feature Allocation](../requirements/feature-allocation.md)

---

<div align="center">

**StudyRoute — Shared Java Model Architecture**

Programming, Data Structures and Algorithms

Higher National Diploma in Software Engineering

National Institute of Business Management

</div>
