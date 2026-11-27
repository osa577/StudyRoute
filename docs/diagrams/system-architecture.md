# StudyRoute — System Architecture

> An Intelligent Study Planning and Learning Path Tool

## 1. Document Information

| Item                  | Details                                         |
| --------------------- | ----------------------------------------------- |
| Project               | StudyRoute                                      |
| Institution           | National Institute of Business Management       |
| Programme             | Higher National Diploma in Software Engineering |
| Module                | Programming, Data Structures and Algorithms     |
| Development Phase     | Phase 3 — Shared System Design                  |
| Document Version      | 1.0                                             |
| Document Status       | Draft for Team Review                           |
| Architectural Pattern | Modular Monolith and Layered Architecture       |

---

## 2. Introduction

This document defines the proposed software architecture of StudyRoute.

The architecture is designed to support the three innovative features specified in the approved coursework proposal while enabling independent development, efficient algorithm implementation, maintainability and system integration.

The application consists of a web-based frontend, a Java Spring Boot backend and a shared MariaDB database.

---

## 3. Architectural Objectives

The architecture aims to achieve the following objectives:

- Support independent development of the three innovative features.
- Maintain separation between presentation, business logic, algorithms and database operations.
- Support efficient implementation of data structures and algorithms.
- Maintain consistent academic data across all features.
- Minimize unnecessary dependencies between development modules.
- Support reusable software components.
- Enable independent unit and integration testing.
- Maintain readable and organized source code.
- Simplify final system integration and deployment.
- Maintain identifiable individual development contributions.

---

## 4. Architectural Pattern

StudyRoute adopts a modular monolithic architecture combined with layered architecture.

### 4.1 Modular Monolithic Architecture

The application operates as a single deployable Spring Boot application containing multiple internal feature modules.

The three innovative features are implemented as separate modules but operate within the same backend application.

### 4.2 Layered Architecture

The application is divided into the following architectural layers:

1. Presentation Layer
2. REST API Layer
3. Business Logic Layer
4. Algorithm Layer
5. Data Access Layer
6. Database Layer

This separation improves maintainability, testing and independent development.

---

## 5. High-Level System Architecture

```mermaid
flowchart TD
    USER[Student] <--> UI

    subgraph FRONTEND[Presentation Layer]
        UI[HTML5 CSS3 JavaScript]
        DASH[Academic Dashboard]
        ROUTEUI[Learning Route Interface]
        DEBTUI[Learning Debt Interface]
        SIMUI[What-If Simulator Interface]

        UI --> DASH
        UI --> ROUTEUI
        UI --> DEBTUI
        UI --> SIMUI
    end

    UI <-->|HTTP and JSON| API

    subgraph BACKEND[Java Spring Boot Backend]

        API[REST API Controllers]

        subgraph FEATURES[Business Logic Layer]
            AUTH[Authentication Service]
            ROUTE[Learning Route Service]
            DEBT[Learning Debt Service]
            SIM[Simulation Service]
            COMMON[Shared Academic Services]
        end

        API --> AUTH
        API --> ROUTE
        API --> DEBT
        API --> SIM
        API --> COMMON

        subgraph ALGORITHMS[Algorithm Layer]
            GRAPH[Directed Graph]
            ADJ[Adjacency List]
            TOPO[Topological Sorting]
            CYCLE[Cycle Detection]
            BFS[Breadth-First Search]
            HEAP[Binary Min-Heap]
            SCHED[Scheduling Algorithm]

            GRAPH --> ADJ
            GRAPH --> TOPO
            GRAPH --> CYCLE
            GRAPH --> BFS
        end

        ROUTE --> GRAPH
        DEBT --> BFS
        DEBT --> HEAP
        SIM --> GRAPH
        SIM --> HEAP
        SIM --> SCHED

        subgraph DATA[Data Access Layer]
            REPO[Java Repositories]
            JDBC[Spring JDBC and JdbcTemplate]

            REPO --> JDBC
        end

        AUTH --> REPO
        ROUTE --> REPO
        DEBT --> REPO
        SIM --> REPO
        COMMON --> REPO

    end

    JDBC <--> DATABASE[(MariaDB StudyRoute Database)]

    classDef frontend fill:#dbeafe,stroke:#2563eb,color:#172554
    classDef service fill:#dcfce7,stroke:#16a34a,color:#14532d
    classDef algorithm fill:#f3e8ff,stroke:#9333ea,color:#581c87
    classDef database fill:#e2e8f0,stroke:#475569,color:#0f172a

    class UI,DASH,ROUTEUI,DEBTUI,SIMUI frontend
    class AUTH,ROUTE,DEBT,SIM,COMMON service
    class GRAPH,ADJ,TOPO,CYCLE,BFS,HEAP,SCHED algorithm
    class REPO,JDBC,DATABASE database
```

---

## 6. Architectural Layers

| Layer                | Technology                   | Responsibility                                  |
| -------------------- | ---------------------------- | ----------------------------------------------- |
| Presentation Layer   | HTML5, CSS3, JavaScript      | User interfaces and client-side interactions    |
| REST API Layer       | Spring Web MVC               | HTTP request processing and JSON responses      |
| Business Logic Layer | Java and Spring Services     | Feature operations and business rules           |
| Algorithm Layer      | Custom Java Classes          | Data structures and algorithm execution         |
| Data Access Layer    | Spring JDBC and JdbcTemplate | Database queries and persistent data operations |
| Database Layer       | MariaDB                      | Relational data storage                         |

### 6.1 Presentation Layer

The presentation layer provides the interfaces through which students interact with StudyRoute.

Responsibilities include:

- Displaying the academic dashboard.
- Collecting student information.
- Managing academic subjects and topics.
- Defining prerequisite relationships.
- Displaying recommended learning pathways.
- Displaying learning debt and recovery plans.
- Managing academic tasks and deadlines.
- Displaying daily and weekly study schedules.
- Creating and comparing hypothetical study scenarios.
- Displaying subject-wise and overall progress.

JavaScript communicates with the backend through REST API endpoints.

The presentation layer must not connect directly to the database.

### 6.2 REST API Layer

The REST API layer provides communication between the frontend and backend.

Responsibilities include:

- Receiving HTTP requests.
- Validating request data.
- Invoking appropriate feature services.
- Returning JSON responses.
- Returning appropriate HTTP status codes.
- Handling application errors consistently.
- Enforcing authentication and authorization requirements.

### 6.3 Business Logic Layer

The business logic layer coordinates the functional operations of StudyRoute.

It retrieves required academic data, validates business rules and invokes the appropriate algorithm components.

Each innovative feature has its own service classes.

### 6.4 Algorithm Layer

The algorithm layer contains the project's core data structures and algorithms.

The algorithms will be implemented as Java classes that can be tested independently of the frontend and database.

The primary planned implementations include:

- Directed Graph
- Adjacency List
- Topological Sorting
- Cycle Detection
- Breadth-First Search
- Binary Min-Heap
- Priority-Based Scheduling
- Scenario Recalculation

Algorithm classes should receive domain data as input and return processing results without directly accessing the database.

### 6.5 Data Access Layer

The data access layer communicates with MariaDB through Spring JDBC.

Responsibilities include:

- Creating database records.
- Retrieving academic information.
- Updating existing records.
- Deleting permitted records.
- Executing parameterized SQL statements.
- Mapping database records to Java objects.
- Supporting transactional operations where required.

### 6.6 Database Layer

The database layer maintains persistent application data.

The proposed data categories include:

- Student information
- Academic subjects
- Learning topics
- Topic prerequisite relationships
- Topic completion and confidence information
- Academic tasks
- Assignment and examination deadlines
- Study availability
- Study schedules
- Study sessions
- Recovery activities
- Simulation scenarios

The exact entities, attributes and relationships will be finalized during database design.

---

## 7. Feature Module Allocation

| Developer    | Assigned Module                             | Git Branch                |
| ------------ | ------------------------------------------- | ------------------------- |
| Methmal      | Prerequisite-Aware Learning Route Generator | feature/route-generator   |
| Appu         | Learning Debt Detector and Recovery Planner | feature/debt-detector     |
| Samarathunga | What-If Study Route Simulator               | feature/what-if-simulator |

Each developer is responsible for the complete implementation of their assigned feature, including frontend, backend, algorithms, database integration and testing.

---

## 8. Feature Architecture

### 8.1 Prerequisite-Aware Learning Route Generator

**Developer:** Methmal

#### Responsibilities

- Subject management.
- Learning topic management.
- Prerequisite relationship management.
- Directed graph construction.
- Adjacency list representation.
- Circular dependency detection.
- Topological sorting.
- Learning pathway generation.
- Identification of eligible learning topics.
- Progress-aware route generation.
- Learning pathway visualization.

#### Component Architecture

```mermaid
flowchart TD
    UI[Learning Route Interface]
    C[Route Controller]
    S[Route Service]
    R[Academic Repository]
    G[Directed Graph]
    A[Adjacency List]
    T[Topological Sort]
    CY[Cycle Detector]
    RESULT[Recommended Learning Pathway]
    DB[(MariaDB)]

    UI --> C
    C --> S
    S --> R
    R <--> DB
    S --> G
    G --> A
    G --> CY
    CY -->|Valid Graph| T
    CY -->|Cycle Detected| ERROR[Validation Error]
    T --> RESULT
    RESULT --> S
    ERROR --> S
    S --> C
    C --> UI
```

#### Primary Data Structure

Directed Graph implemented using an adjacency list.

#### Primary Algorithm

Kahn's Topological Sorting Algorithm.

#### Expected Complexity

- Graph construction: O(V + E)
- Topological sorting: O(V + E)
- Cycle detection: O(V + E)
- Graph storage: O(V + E)

V represents the number of learning topics.

E represents the number of prerequisite relationships.

---

### 8.2 Learning Debt Detector and Recovery Planner

**Developer:** Appu

#### Responsibilities

- Academic task management.
- Assignment and examination deadline management.
- Identification of incomplete foundational topics.
- Confidence-level evaluation.
- Dependency impact analysis.
- Recovery priority calculation.
- Binary min-heap implementation.
- Revision activity recommendations.
- Recovery plan generation.
- Recovery progress tracking.

#### Component Architecture

```mermaid
flowchart TD
    UI[Learning Debt Interface]
    C[Debt Controller]
    S[Debt Service]
    R[Academic Repository]
    DB[(MariaDB)]

    UI --> C
    C --> S
    S --> R
    R <--> DB

    S --> DETECT[Identify Incomplete Foundational Topics]
    DETECT --> IMPACT[Dependency Impact Analysis]
    IMPACT --> PRIORITY[Calculate Recovery Priority]
    PRIORITY --> HEAP[Binary Min-Heap]
    HEAP --> PLAN[Generate Recovery Plan]
    PLAN --> S
    S --> C
    C --> UI
```

#### Supporting Data Structure

Binary Min-Heap.

#### Supporting Algorithms

- Graph Traversal
- Breadth-First Search
- Priority Calculation
- Heap Insertion
- Heap Extraction

#### Expected Complexity

- Graph traversal: O(V + E)
- Heap insertion: O(log n)
- Heap extraction: O(log n)
- Minimum element lookup: O(1)
- Heap construction: O(n)

A smaller heap priority key represents a higher processing priority.

Only prerequisite-eligible recovery activities may be selected for immediate scheduling.

---

### 8.3 What-If Study Route Simulator

**Developer:** Samarathunga

#### Responsibilities

- Study availability management.
- Study session management.
- Daily and weekly schedule generation.
- Missed session simulation.
- Available study time simulation.
- Academic deadline evaluation.
- Alternative schedule generation.
- Scheduling conflict identification.
- Original and simulated schedule comparison.
- Scenario acceptance or rejection.

#### Component Architecture

```mermaid
flowchart TD
    UI[What-If Simulator Interface]
    C[Simulation Controller]
    S[Simulation Service]
    R[Schedule Repository]
    DB[(MariaDB)]

    UI --> C
    C --> S
    S --> R
    R <--> DB

    S --> ORIGINAL[Retrieve Original Study Plan]
    ORIGINAL --> COPY[Create Independent Scenario Copy]
    COPY --> CHANGE[Apply Hypothetical Changes]
    CHANGE --> VALIDATE[Validate Constraints]
    VALIDATE --> RECALC[Recalculate Study Schedule]
    RECALC --> COMPARE[Compare Original and Simulated Plans]
    COMPARE --> RESULT[Return Simulation Results]
    RESULT --> UI

    UI --> DECISION{Accept Scenario?}
    DECISION -->|Yes| APPLY[Validate and Save Revised Plan]
    APPLY --> S
    DECISION -->|No| DISCARD[Discard Scenario]
```

#### Supporting Data Structures

- Directed Graph
- Adjacency List
- Binary Min-Heap

#### Supporting Algorithms

- Topological Sorting
- Priority-Based Scheduling
- Scenario Recalculation

The scheduling algorithm must consider:

- Topic prerequisites.
- Task priorities.
- Academic deadlines.
- Estimated task durations.
- Available study hours.
- Preferred study times.
- Missed study sessions.

The original study plan must remain unchanged until the student explicitly accepts a simulated plan.

The computational complexity will be determined after finalizing the scheduling algorithm.

---

## 9. Shared Module Architecture

The following components will be shared across the three feature modules:

| Shared Component          | Purpose                                           |
| ------------------------- | ------------------------------------------------- |
| Authentication            | Student authentication and access control         |
| Academic Models           | Consistent representation of academic information |
| Academic Repositories     | Shared academic database operations               |
| Graph Interfaces          | Reusable prerequisite graph operations            |
| Heap Interfaces           | Reusable task prioritization operations           |
| API Error Handling        | Consistent application error responses            |
| Validation                | Shared input validation rules                     |
| Application Configuration | Centralized backend configuration                 |
| UI Components             | Consistent application layout and styling         |
| Dashboard                 | Integrated academic information and progress      |

Shared component ownership and interfaces must be agreed upon before implementation.

Feature modules must not duplicate shared data structures or directly depend on another feature's private implementation.

---

## 10. Backend Package Structure

```text
backend/
└── src/
    ├── main/
    │   ├── java/
    │   │   └── com/studyroute/backend/
    │   │       ├── auth/
    │   │       ├── common/
    │   │       │   ├── model/
    │   │       │   ├── dto/
    │   │       │   ├── repository/
    │   │       │   ├── service/
    │   │       │   ├── contract/
    │   │       │   └── exception/
    │   │       ├── config/
    │   │       ├── controller/
    │   │       │   └── TestController.java
    │   │       ├── features/
    │   │       │   ├── routegenerator/
    │   │       │   │   ├── controller/
    │   │       │   │   ├── service/
    │   │       │   │   ├── repository/
    │   │       │   │   ├── algorithm/
    │   │       │   │   ├── model/
    │   │       │   │   └── dto/
    │   │       │   ├── debtdetector/
    │   │       │   │   ├── controller/
    │   │       │   │   ├── service/
    │   │       │   │   ├── repository/
    │   │       │   │   ├── algorithm/
    │   │       │   │   ├── model/
    │   │       │   │   └── dto/
    │   │       │   └── whatifsimulator/
    │   │       │       ├── controller/
    │   │       │       ├── service/
    │   │       │       ├── repository/
    │   │       │       ├── algorithm/
    │   │       │       ├── model/
    │   │       │       └── dto/
    │   │       └── BackendApplication.java
    │   └── resources/
    │       └── application.properties
    └── test/
```

This package structure represents the proposed architecture.

Additional packages will be created during shared foundation implementation.

---

## 11. Proposed Frontend Structure

```text
frontend/
├── index.html
├── pages/
│   ├── auth/
│   ├── dashboard/
│   ├── route-generator/
│   ├── debt-detector/
│   └── what-if-simulator/
├── assets/
│   ├── css/
│   │   ├── common/
│   │   └── features/
│   ├── js/
│   │   ├── common/
│   │   ├── api/
│   │   └── features/
│   └── images/
└── components/
```

Each developer will maintain the frontend files associated with their assigned feature.

Shared styles, API utilities, navigation and application components must be coordinated collectively.

The frontend serving strategy will be finalized before implementation to ensure consistent communication with the Spring Boot backend.

---

## 12. Request Processing Sequence

The following sequence illustrates the generation of a prerequisite-aware learning pathway.

```mermaid
sequenceDiagram
    actor Student
    participant UI as Web Frontend
    participant C as Route Controller
    participant S as Route Service
    participant R as Repository
    participant DB as MariaDB
    participant G as Graph Algorithm

    Student->>UI: Request learning route
    UI->>C: Send HTTP request
    C->>S: Validate and process request
    S->>R: Retrieve topics and prerequisites
    R->>DB: Execute parameterized SQL queries
    DB-->>R: Return academic records
    R-->>S: Return domain objects
    S->>G: Construct directed graph
    G->>G: Validate prerequisite relationships
    G->>G: Apply topological sorting

    alt Valid prerequisite graph
        G-->>S: Return valid learning sequence
        S-->>C: Return learning pathway
        C-->>UI: Return JSON success response
        UI-->>Student: Display recommended pathway
    else Circular prerequisite relationship
        G-->>S: Return cycle detection result
        S-->>C: Return validation error
        C-->>UI: Return JSON error response
        UI-->>Student: Display meaningful error
    end
```

---

## 13. Feature Integration Architecture

```mermaid
flowchart TD
    DATA[(Shared Academic Data)]

    DATA --> ROUTE[Learning Route Generator]
    DATA --> DEBT[Learning Debt Detector]
    DATA --> SIM[What-If Simulator]

    ROUTE --> PATH[Recommended Learning Pathways]
    DEBT --> RECOVERY[Prioritized Recovery Activities]
    SIM --> SCHEDULE[Alternative Study Schedules]

    PATH --> SCHEDULER[Study Schedule Processing]
    RECOVERY --> SCHEDULER
    SCHEDULER --> SIM

    PATH --> DASH[Academic Dashboard]
    RECOVERY --> DASH
    SCHEDULE --> DASH

    DASH --> STUDENT[Student]
```

The three features share academic information but remain independently accessible.

Reusable graph and heap operations will be exposed through agreed interfaces.

Feature integration must preserve:

- Consistent academic identifiers.
- Valid prerequisite relationships.
- Student-specific data isolation.
- Accurate learning progress.
- Valid study schedules.
- Consistent priority definitions.
- Original schedule integrity during simulation.

---

## 14. Technology Architecture

| Component               | Selected Technology |
| ----------------------- | ------------------- |
| Backend Language        | Java 25 target      |
| Backend Framework       | Spring Boot 4.2.0   |
| REST API Framework      | Spring Web MVC      |
| Database Access         | Spring JDBC         |
| Database                | MariaDB             |
| Database Driver         | MariaDB Connector/J |
| Build Management        | Apache Maven        |
| Frontend Structure      | HTML5               |
| Frontend Styling        | CSS3                |
| Frontend Logic          | JavaScript          |
| Embedded Web Server     | Apache Tomcat       |
| Backend IDE             | Apache NetBeans     |
| Frontend IDE            | Visual Studio Code  |
| Database Administration | SQLTools            |
| Local Database Service  | XAMPP               |
| API Testing             | Postman             |
| Backend Testing         | JUnit               |
| Version Control         | Git                 |
| Repository Hosting      | GitHub              |
| Documentation           | Markdown            |
| Architecture Diagrams   | Mermaid             |

The Maven configuration remains the authoritative source for backend dependency and framework versions.

---

## 15. Security Architecture

StudyRoute will apply the following security principles:

- Passwords must be securely hashed.
- Database credentials must remain outside version control.
- SQL operations must use parameterized queries.
- Student-specific records must be protected against unauthorized access.
- User inputs must be validated.
- Sensitive configuration information must not be exposed in API responses.
- Database users must receive only the required permissions.
- Authentication and authorization must be enforced by the backend.
- Internal exception details must not be exposed to users.
- Development diagnostic endpoints must be restricted or removed before production deployment.

The specific authentication mechanism will be finalized during shared system design.

---

## 16. Error Handling Architecture

The system should maintain a consistent API error response format.

The following HTTP status codes are proposed:

| HTTP Status               | Meaning                                      |
| ------------------------- | -------------------------------------------- |
| 200 OK                    | Successful request                           |
| 201 Created               | Successfully created resource                |
| 204 No Content            | Successful operation without a response body |
| 400 Bad Request           | Invalid input                                |
| 401 Unauthorized          | Authentication required                      |
| 403 Forbidden             | Access denied                                |
| 404 Not Found             | Requested resource unavailable               |
| 409 Conflict              | Resource or business-rule conflict           |
| 500 Internal Server Error | Unexpected server error                      |

A shared exception-handling mechanism should provide meaningful errors without exposing sensitive implementation details.

Detailed response formats will be finalized during REST API contract design.

---

## 17. Deployment Architecture

```mermaid
flowchart LR
    subgraph PC[Developer Computer]
        BROWSER[Web Browser]
        FRONTEND[HTML CSS JavaScript]
        SERVER[Spring Boot Embedded Tomcat]
        APP[StudyRoute Java Application]
        DB[(Local MariaDB)]

        BROWSER --> FRONTEND
        FRONTEND <-->|HTTP REST API| SERVER
        SERVER --> APP
        APP <-->|Spring JDBC| DB
    end

    GITHUB[(GitHub Repository)]
    GITHUB <-->|Git Pull and Push| PC
```

### Local Development Environment

| Component              | Configuration                |
| ---------------------- | ---------------------------- |
| Spring Boot Server     | localhost:8080               |
| MariaDB Server         | 127.0.0.1:3306               |
| Database Name          | studyroute                   |
| Database Configuration | application.properties       |
| Private Credentials    | application-local.properties |
| Source Code Management | Shared GitHub Repository     |

Each developer maintains an independent local development environment.

All developers use the same shared schema and application contracts.

---

## 18. Testing Architecture

| Testing Level       | Responsibility                                |
| ------------------- | --------------------------------------------- |
| Unit Testing        | Verify individual Java classes and algorithms |
| Algorithm Testing   | Verify graph, heap and scheduling correctness |
| Repository Testing  | Verify database operations                    |
| Service Testing     | Verify business logic                         |
| API Testing         | Verify HTTP requests and responses            |
| UI Testing          | Verify frontend interactions                  |
| Integration Testing | Verify cooperation between features           |
| Performance Testing | Evaluate algorithm efficiency                 |
| Regression Testing  | Verify existing features after modifications  |

Each developer must maintain testing evidence for their individual feature.

---

## 19. Collaboration Architecture

```mermaid
flowchart TD
    MAIN[main — Shared Foundation]

    MAIN --> ROUTE[feature/route-generator]
    MAIN --> DEBT[feature/debt-detector]
    MAIN --> SIM[feature/what-if-simulator]

    ROUTE --> TEST1[Individual Feature Testing]
    DEBT --> TEST2[Individual Feature Testing]
    SIM --> TEST3[Individual Feature Testing]

    TEST1 --> PR1[Pull Request]
    TEST2 --> PR2[Pull Request]
    TEST3 --> PR3[Pull Request]

    PR1 --> REVIEW[Code Review and Integration]
    PR2 --> REVIEW
    PR3 --> REVIEW

    REVIEW --> FINAL[Integrated main Branch]
```

### Collaboration Rules

- Each developer works on their assigned feature branch.
- Shared foundation changes must be coordinated.
- Individual contributions must remain identifiable.
- Developers must not commit private credentials.
- Shared database changes require team agreement.
- Completed features must be tested before integration.
- Pull requests should be used for feature integration.
- All developers must understand their own implementations.
- All developers must understand the overall application for the viva.

---

## 20. Architectural Justification

The modular monolithic architecture is suitable for StudyRoute because the application contains three closely related academic planning features.

A single backend application simplifies communication between modules and avoids the additional complexity of independently deployed services.

The shared database maintains consistent academic information across learning route generation, learning debt analysis and study schedule simulation.

The layered architecture improves separation of concerns and enables independent testing of algorithms, services and database operations.

The feature-based package structure supports parallel development and helps maintain identifiable individual contributions.

The directed graph and binary min-heap implementations remain central to the application's functionality, supporting the learning objectives of the Programming, Data Structures and Algorithms coursework.

---

## 21. Requirements Traceability

| Architectural Component               | Requirement References |
| ------------------------------------- | ---------------------- |
| Authentication and Student Management | FR-001 to FR-005       |
| Subject and Topic Management          | FR-006 to FR-013       |
| Academic Task Management              | FR-014 to FR-021       |
| Study Availability and Scheduling     | FR-022 to FR-027       |
| Learning Route Generator              | FR-028 to FR-037       |
| Learning Debt Recovery Planner        | FR-038 to FR-047       |
| What-If Simulator                     | FR-048 to FR-058       |
| Dashboard and Progress Monitoring     | FR-059 to FR-065       |
| Application Quality and Security      | NFR-001 to NFR-020     |

---

## 22. Pending Design Decisions

The following items will be finalized during subsequent Phase 3 activities:

- Entity Relationship Diagram
- Relational Database Schema
- Data Dictionary
- Shared Java Domain Models
- Shared Algorithm Interfaces
- REST API Contracts
- Authentication Mechanism and Ownership
- Frontend Serving Strategy
- Common UI Design System
- Detailed Scheduling Algorithm
- Algorithm Pseudocode
- Database Transaction Boundaries
- Team Architecture Review

---

## 23. Reference Documents

- Approved StudyRoute Coursework Proposal
- NIBM PDSA Coursework Assessment Announcement
- [Functional Requirements](../requirements/functional-requirements.md)
- [Non-Functional Requirements](../requirements/non-functional-requirements.md)
- [Feature Allocation](../requirements/feature-allocation.md)
- [Project Scope](../requirements/project-scope.md)
- [Literature Review](../research/literature-review.md)

---

<div align="center">

**StudyRoute — Shared System Design**

Programming, Data Structures and Algorithms

Higher National Diploma in Software Engineering

National Institute of Business Management

</div>
