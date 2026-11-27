# StudyRoute — System Design Specification

> An Intelligent Study Planning and Learning Path Tool

## 1. Document Information

| Item | Details |
|---|---|
| Project | StudyRoute |
| Institution | National Institute of Business Management |
| Programme | Higher National Diploma in Software Engineering |
| Module | Programming, Data Structures and Algorithms |
| Development Phase | Phase 3 — Shared System Design |
| Document Version | 1.0 |
| Document Status | Draft for Team Review |
| Repository | StudyRoute |

---

## 2. Development Team

| Student Index | Developer | Role |
|---|---|---|
| COHNDSE261P-004 | Methmal | Team Leader and Feature Developer |
| COHNDSE261P-013 | Appu | Feature Developer |
| COHNDSE261P-007 | Samarathunga | Feature Developer |

Each developer is responsible for the complete
implementation of their assigned innovative feature.

Individual responsibilities include frontend development,
backend development, database integration, algorithm
implementation, testing and technical documentation.

---

## 3. Executive Summary

StudyRoute is an intelligent academic planning and
learning path application designed to help students
organize their learning activities, manage academic
deadlines and improve study planning.

The application uses directed graph representations,
topological sorting, dependency analysis, binary
min-heap operations and scheduling algorithms to
provide personalized academic planning functionality.

The system consists of three innovative features:

1. Prerequisite-Aware Learning Route Generator.
2. Learning Debt Detector and Recovery Planner.
3. What-If Study Route Simulator.

The three features operate within a shared Java
Spring Boot application and MariaDB database while
maintaining independent development responsibilities.

This document establishes the central technical
reference for StudyRoute development.

---

## 4. System Design Document Index

The following documents collectively define the
technical architecture of StudyRoute.

| ID | Design Document | Purpose |
|---|---|---|
| SD-001 | [System Architecture](diagrams/system-architecture.md) | Application layers and module architecture |
| SD-002 | [Entity Relationship Diagram](diagrams/entity-relationship-diagram.md) | Database entities and relationships |
| SD-003 | [Relational Database Schema](diagrams/relational-database-schema.md) | Relations, keys and integrity constraints |
| SD-004 | [Data Dictionary](diagrams/data-dictionary.md) | Database attribute specifications |
| SD-005 | [Shared Java Models](diagrams/shared-java-models.md) | Domain models and Java interfaces |
| SD-006 | [REST API Contracts](api/rest-api-contracts.md) | Frontend-backend communication |
| SD-007 | [Common UI/UX Design](diagrams/ui-ux-design.md) | Visual identity and interface standards |
| SD-008 | [Algorithm Design](diagrams/algorithm-design.md) | Data structures, pseudocode and complexity |

These documents form the shared design baseline.

Conflicting specifications must be resolved and
updated before implementing affected components.

---

## 5. Requirements and Research References

### Requirements Documentation

- [Functional Requirements](requirements/functional-requirements.md)
- [Non-Functional Requirements](requirements/non-functional-requirements.md)
- [Feature Allocation](requirements/feature-allocation.md)
- [Project Scope](requirements/project-scope.md)

### Research Documentation

- [Literature Review](research/literature-review.md)
- [Competitor Analysis](research/competitor-analysis.md)
- [Research References](research/references.md)

The approved coursework proposal and assessment
announcement remain the authoritative sources
for coursework scope and assessment requirements.

The internal design documents establish the proposed
technical approach for satisfying those requirements.

---

## 6. System Architecture Overview

```mermaid
flowchart TD
    STUDENT[Student]
    UI[HTML5 CSS3 JavaScript Frontend]
    API[Spring Boot REST API]

    STUDENT <--> UI
    UI <-->|HTTP and JSON| API

    API --> ROUTE[Learning Route Generator]
    API --> DEBT[Learning Debt Detector]
    API --> SIM[What-If Simulator]
    API --> SHARED[Shared Application Services]

    ROUTE --> GRAPH[Directed Graph and Topological Sorting]
    DEBT --> BFS[Breadth-First Search]
    DEBT --> HEAP[Binary Min-Heap]

    SIM --> GRAPH
    SIM --> HEAP
    SIM --> SCHEDULE[Constraint-Aware Scheduling]

    ROUTE --> REPO[Repository Layer]
    DEBT --> REPO
    SIM --> REPO
    SHARED --> REPO

    REPO <-->|Spring JDBC| DB[(MariaDB)]
```

The system adopts a modular monolithic architecture
combined with layered architecture.

The application will be developed as one integrated
software product rather than three separate systems.

---

## 7. Technology Stack

| Component | Selected or Proposed Technology |
|---|---|
| Programming Language | Java |
| Java Target Version | 25 |
| Backend Framework | Spring Boot |
| REST Framework | Spring Web MVC |
| Authentication | Spring Security |
| Password Hashing | BCrypt |
| Database | MariaDB |
| Database Engine | InnoDB |
| Database Connectivity | MariaDB Connector/J |
| Data Access | Spring JDBC and JdbcTemplate |
| Build Management | Apache Maven |
| Frontend | HTML5, CSS3, JavaScript |
| Web Server | Embedded Apache Tomcat |
| Backend Development IDE | Apache NetBeans |
| Frontend Development IDE | Visual Studio Code |
| Local Database Service | XAMPP |
| Database Management | SQLTools |
| API Testing | Postman |
| Java Testing | JUnit |
| Version Control | Git |
| Repository Hosting | GitHub |
| Git Client | GitHub Desktop |
| Documentation | Markdown |
| Technical Diagrams | Mermaid |

The existing pom.xml remains the authoritative
source for actual backend dependency versions.

Additional dependencies must be reviewed before
being introduced into the shared application.

---

## 8. Individual Feature Responsibilities

### 8.1 Methmal

**Feature:** Prerequisite-Aware Learning Route Generator

**Branch:** feature/route-generator

Responsibilities:

- Subject management.
- Topic management.
- Prerequisite management.
- Directed graph implementation.
- Adjacency list representation.
- Cycle detection.
- Kahn's topological sorting.
- Prerequisite eligibility analysis.
- Recommended learning pathway generation.
- Graph visualization.
- Feature-specific REST API implementation.
- Feature-specific frontend implementation.
- Database integration.
- Algorithm and feature testing.

### 8.2 Appu

**Feature:** Learning Debt Detector and Recovery Planner

**Branch:** feature/debt-detector

Responsibilities:

- Academic task management.
- Assignment and examination deadlines.
- Learning debt identification.
- Confidence analysis.
- Breadth-first dependency impact analysis.
- Recovery priority calculation.
- Custom binary min-heap implementation.
- Academic task prioritization.
- Recovery plan generation.
- Revision recommendations.
- Recovery activity progress management.
- Feature-specific REST API implementation.
- Feature-specific frontend implementation.
- Database integration.
- Algorithm and feature testing.

### 8.3 Samarathunga

**Feature:** What-If Study Route Simulator

**Branch:** feature/what-if-simulator

Responsibilities:

- Study availability management.
- Daily and weekly study schedules.
- Constraint-aware scheduling.
- Priority-based activity selection.
- Study session management.
- Independent scenario state creation.
- Hypothetical study schedule modification.
- Alternative schedule generation.
- Original and simulated schedule comparison.
- Simulation acceptance and discard.
- Feature-specific REST API implementation.
- Feature-specific frontend implementation.
- Database integration.
- Algorithm and feature testing.

---

## 9. Proposed Shared Component Allocation

The following additional responsibilities are
proposed for the shared application foundation.

| Component | Proposed Owner |
|---|---|
| Shared database initialization | Methmal |
| Physical database schema | Methmal |
| Common Java package foundation | Methmal |
| Topic progress management | Methmal |
| Authentication and authorization | Appu |
| Registration and login | Appu |
| Student profile management | Appu |
| Shared CSS design system | Samarathunga |
| Application layout and navigation | Samarathunga |
| Dashboard | Samarathunga |
| Common JavaScript API client | Samarathunga |
| Shared model review | All Developers |
| Common API error conventions | All Developers |
| Integration testing | All Developers |
| Final documentation | All Developers |

This allocation requires team approval.

Shared responsibilities must not replace or reduce
the individual innovative feature responsibilities.

Workload distribution must be reviewed before
development begins.

---

## 10. Shared Database Baseline

The proposed database contains 13 tables.

### Shared Tables

- students
- topic_progress

### Learning Route Generator Tables

- subjects
- topics
- topic_prerequisites

### Learning Debt Detector Tables

- academic_tasks
- recovery_plans
- recovery_items

### What-If Simulator Tables

- study_availability
- study_schedules
- study_sessions
- simulation_scenarios
- simulation_sessions

All developers will maintain independent local
MariaDB databases using the same approved schema.

The physical database structure must be established
through shared SQL scripts.

```text
database/
├── setup.sql
├── schema.sql
├── seed.sql
└── validation.sql
```

No developer may introduce incompatible database
changes without team coordination.

The application database account must not require
administrative schema-management privileges.

---

## 11. Shared Backend Standards

The common Java package is:

```text
com.studyroute.backend
```

The proposed backend structure is:

```text
com.studyroute.backend/
├── auth/
├── common/
│   ├── model/
│   ├── dto/
│   ├── contract/
│   ├── repository/
│   ├── service/
│   └── exception/
├── config/
├── controller/
└── features/
    ├── routegenerator/
    ├── debtdetector/
    └── whatifsimulator/
```

Each feature maintains its own controllers, services,
repositories, algorithms and feature-specific models
where appropriate.

Shared academic models must not be independently
duplicated inside multiple feature packages.

Core algorithms must remain independent from
HTTP requests and direct database operations.

---

## 12. Shared Frontend Standards

All frontend developers must follow the common
StudyRoute UI/UX design specification.

```text
frontend/
├── index.html
├── pages/
│   ├── auth/
│   ├── dashboard/
│   ├── profile/
│   ├── progress/
│   ├── route-generator/
│   ├── debt-detector/
│   └── what-if-simulator/
├── components/
└── assets/
    ├── css/
    │   ├── common/
    │   └── features/
    ├── js/
    │   ├── common/
    │   ├── api/
    │   └── features/
    └── images/
```

### Common Design Identity

Application Name: StudyRoute

Proposed Slogan:

Better Plans. Clearer Paths. Smarter Learning.

| Design Element | Value |
|---|---|
| Primary Colour | #2563EB |
| Sidebar Colour | #0F172A |
| Background Colour | #F8FAFC |
| Route Generator Accent | #2563EB |
| Debt Detector Accent | #16A34A |
| Simulator Accent | #9333EA |
| Typography | Inter with system font fallback |

Feature-specific CSS must be scoped to its
respective feature interfaces.

Shared styles and navigation must be coordinated
to prevent merge conflicts.

---

## 13. API Integration Standards

The proposed API base path is:

```text
/api/v1
```

Local development server:

```text
http://localhost:8080
```

API communication uses JSON.

All modules must follow the agreed:

- URL naming conventions.
- HTTP methods.
- Request DTO formats.
- Response DTO formats.
- HTTP status codes.
- Error response structures.
- Authentication requirements.
- Validation rules.
- Student ownership checks.

Internal Java modules should communicate through
shared service interfaces rather than HTTP calls
to controllers within the same application.

The REST API contract document defines the
proposed public communication standards.

---

## 14. Security Architecture

The proposed authentication architecture uses
Spring Security with server-side sessions.

Security requirements include:

- Secure BCrypt password hashing.
- HttpOnly session cookies.
- Appropriate SameSite cookie settings.
- Secure cookies for HTTPS deployments.
- CSRF protection for state-changing operations.
- Session invalidation during logout.
- Student-specific authorization.
- Parameterized SQL queries.
- Backend request validation.
- Private credential protection.
- Consistent public error responses.
- Protection against unauthorized resource access.

The frontend must not store account passwords
or private database credentials.

Authentication-related dependencies, session
configuration and CSRF handling must be tested
during shared foundation implementation.

---

## 15. Data Structure Integration

```mermaid
flowchart TD
    TOPICS[Learning Topics]
    EDGES[Prerequisite Relationships]
    PROGRESS[Learning Progress]
    TASKS[Academic Tasks]
    TIME[Study Availability]

    TOPICS --> GRAPH[Directed Graph]
    EDGES --> GRAPH

    GRAPH --> TOPO[Topological Sorting]
    TOPO --> ROUTE[Learning Route]

    GRAPH --> IMPACT[Dependency Impact Analysis]
    PROGRESS --> IMPACT
    IMPACT --> DEBT[Learning Debt]

    DEBT --> PRIORITY[Priority Calculation]
    TASKS --> PRIORITY
    PRIORITY --> HEAP[Custom Binary Min-Heap]

    HEAP --> RECOVERY[Recovery Plan]

    ROUTE --> SCHEDULER[Scheduling Engine]
    RECOVERY --> SCHEDULER
    TASKS --> SCHEDULER
    TIME --> SCHEDULER

    SCHEDULER --> ORIGINAL[Original Schedule]
    ORIGINAL --> SIM[What-If Scenario]
    SIM --> ALTERNATIVE[Alternative Schedule]
```

The directed graph is the primary data structure.

The binary min-heap supports priority-based
academic activity processing.

Each developer must maintain identifiable
algorithm implementation evidence.

The scheduling engine may reuse shared data
structures but must contain independently
developed scheduling and simulation logic.

---

## 16. Technical Decision Register

| ID | Proposed Decision | Status |
|---|---|---|
| ADR-001 | Modular monolithic architecture | Pending approval |
| ADR-002 | Layered backend architecture | Pending approval |
| ADR-003 | MariaDB relational database | Pending approval |
| ADR-004 | Spring JDBC data access | Pending approval |
| ADR-005 | Shared immutable Java domain models | Pending approval |
| ADR-006 | Versioned REST API | Pending approval |
| ADR-007 | Session-based authentication | Pending approval |
| ADR-008 | BCrypt password hashing | Pending approval |
| ADR-009 | Same-origin frontend hosting | Pending approval |
| ADR-010 | Directed graph and adjacency list | Pending approval |
| ADR-011 | Kahn topological sorting | Pending approval |
| ADR-012 | Custom binary min-heap | Pending approval |
| ADR-013 | Breadth-first dependency analysis | Pending approval |
| ADR-014 | Constraint-aware greedy scheduling | Pending approval |
| ADR-015 | Independent simulation state | Pending approval |
| ADR-016 | Transactional simulation acceptance | Pending approval |
| ADR-017 | Independent feature branches | Established workflow |
| ADR-018 | Common frontend design system | Pending approval |
| ADR-019 | UTC timestamp storage convention | Pending approval |
| ADR-020 | Proposed shared component allocation | Pending approval |

Approved decisions must be reflected consistently
in all related design documents.

---

## 17. Outstanding Technical Decisions

The following issues must be resolved by the team
before implementing the affected components.

### 17.1 Database and Time Representation

The current database design uses TIME columns for
availability boundaries while the Java models and
REST API use integer minutes.

Recommended resolution:

Use integer minute columns in the physical database
as well, with the following constraints:

- start_minute: 0 to 1439.
- end_minute: 1 to 1440.
- start_minute must be smaller than end_minute.

This removes the special JDBC representation problem
associated with the 24:00 end-of-day boundary.

If approved, the ERD, relational schema and data
dictionary must be updated before SQL implementation.

### 17.2 Authentication

Finalize:

- Password requirements.
- Spring Security dependencies.
- JSON login processing.
- Session configuration.
- Exact CSRF token and header contract.
- Registration and authentication error handling.

### 17.3 Graph Contracts

Finalize:

- Invalid graph exception behavior.
- Graph construction interface.
- Deterministic iteration order.
- Exact cycle path reporting.
- Reopened prerequisite behavior.

Kahn's algorithm must return a processed count
even for a cyclic graph.

A cycle path requires additional processing.

### 17.4 Learning Debt Contracts

Finalize:

- Confidence threshold.
- Recovery priority weights.
- General academic task priority calculation.
- Recovery activity duration calculation.
- Priority comparator and tie-breaking rules.
- Debt detection and dependency impact criteria.

The proposed confidence and priority formulas
are application heuristics, not independently
validated educational measurements.

### 17.5 Scheduling Contracts

Finalize:

- Remaining workload calculation.
- Historical completed-session accounting.
- Session splitting rules.
- Academic task prerequisite requirements.
- Preferred time allocation strategy.
- Activity eligibility updates.
- Handling of overdue tasks.
- Unscheduled activity explanations.

The scheduler must distinguish between actual
topic completion and projected completion.

A schedule must never create false completion
records merely because study time was allocated.

### 17.6 Simulation Contracts

Finalize:

- Simulation input and result JSON structures.
- Historical session preservation.
- Source-session matching.
- Stale scenario detection.
- Academic change confirmation.
- Schedule activation rules.
- Transaction boundaries.

Schedule activation must occur before committing
the simulation acceptance transaction.

### 17.7 API Contracts

Finalize the exact request and response DTOs
for endpoints that currently have only preliminary
examples.

PATCH requests must distinguish between omitted
properties and explicit null values.

Schedule warnings and unscheduled activity results
must remain available or reproducible when a saved
schedule is retrieved.

### 17.8 Frontend Serving

Verify:

- Maven frontend resource packaging.
- Spring Boot static resource configuration.
- Development-time frontend refresh.
- Same-origin frontend and API access.
- Application navigation.
- Shared CSS contrast and accessibility.

These outstanding decisions must not be treated
as completed implementation or testing work.

---

## 18. Git Collaboration Workflow

```mermaid
flowchart TD
    MAIN[main - Approved Shared Foundation]

    MAIN --> A[feature/route-generator]
    MAIN --> B[feature/debt-detector]
    MAIN --> C[feature/what-if-simulator]

    A --> TA[Route Testing]
    B --> TB[Debt Testing]
    C --> TC[Simulator Testing]

    TA --> PRA[Pull Request]
    TB --> PRB[Pull Request]
    TC --> PRC[Pull Request]

    PRA --> REVIEW[Team Review]
    PRB --> REVIEW
    PRC --> REVIEW

    REVIEW --> INTEGRATION[Integration Testing]
    INTEGRATION --> FINAL[Updated main]
```

### Collaboration Rules

- Work on the assigned feature branch.
- Pull approved shared changes regularly.
- Write meaningful commit messages.
- Maintain identifiable individual contributions.
- Coordinate changes to shared files.
- Do not commit passwords or private configuration.
- Test changes before opening pull requests.
- Review integration changes before merging.
- Resolve merge conflicts collaboratively.
- Maintain a functional main branch.

Shared foundation changes must be coordinated
through an agreed team workflow.

---

## 19. Development Phase Roadmap

| Phase | Description | Current Status |
|---|---|---|
| Phase 1 | Project Preparation | Completed |
| Phase 2 | Research and Requirements | Drafts prepared; team review pending |
| Phase 3 | Shared System Design | Team review pending |
| Phase 4 | Shared Foundation Implementation | Pending |
| Phase 5 | Independent Feature Development | Pending |
| Phase 6 | Integration and System Testing | Pending |
| Phase 7 | Documentation and Final Submission | Pending |

Phase completion requires verification of the
relevant deliverables.

Draft documentation alone does not establish
successful implementation or testing.

---

## 20. Phase 4 Implementation Plan

The shared foundation implementation will
establish the common technical components needed
for independent feature development.

### Step 4.1 — Database Foundation

- Finalize approved database specifications.
- Create the physical SQL schema.
- Define keys and integrity constraints.
- Create fictional demonstration datasets.
- Verify database initialization.
- Verify all developer database environments.

### Step 4.2 — Java Foundation

- Establish shared Java packages.
- Implement approved domain models.
- Implement common enumerations.
- Establish repository mapping standards.
- Create agreed internal service contracts.

### Step 4.3 — Shared API Infrastructure

- Implement common API response structures.
- Implement centralized exception handling.
- Establish request validation conventions.
- Verify diagnostic endpoints.

### Step 4.4 — Authentication Foundation

- Configure authentication dependencies.
- Implement student registration.
- Implement login and logout.
- Implement session-based access control.
- Implement student profile operations.
- Verify authorization and CSRF protection.

### Step 4.5 — Frontend Foundation

- Establish the frontend directory structure.
- Implement common CSS design tokens.
- Implement application layout.
- Implement shared navigation.
- Implement common JavaScript API utilities.
- Verify frontend resource packaging.

### Step 4.6 — Common Application Services

- Implement approved topic progress operations.
- Establish dashboard integration contracts.
- Implement available dashboard functionality.
- Prepare integration points for pending features.

### Step 4.7 — Foundation Verification

- Verify backend compilation.
- Verify database connectivity.
- Verify frontend serving.
- Verify common API behavior.
- Verify authentication.
- Execute shared foundation tests.

### Step 4.8 — Team Synchronization

- Review shared implementation.
- Merge approved foundation changes.
- Push the updated main branch.
- Synchronize all three feature branches.
- Verify each developer's local environment.

Independent algorithm and feature implementations
will proceed during Phase 5.

---

## 21. Testing and Acceptance Criteria

Before Phase 5 begins, the shared foundation
should satisfy the following conditions.

- [ ] Backend builds successfully.
- [ ] Spring Boot application starts successfully.
- [ ] MariaDB connection operates successfully.
- [ ] Approved database tables are created.
- [ ] Database constraints are validated.
- [ ] All developers use the same schema.
- [ ] Shared Java models compile.
- [ ] Common API responses operate consistently.
- [ ] Authentication operates successfully.
- [ ] Unauthorized private access is rejected.
- [ ] Frontend loads successfully.
- [ ] Frontend communicates with the backend.
- [ ] Shared navigation operates successfully.
- [ ] Common CSS design system is available.
- [ ] Private credentials are excluded from Git.
- [ ] Feature branches contain the approved foundation.
- [ ] All developers can run the project locally.

The team must collect actual test evidence before
marking these criteria as completed.

---

## 22. Risk Management

| Risk | Mitigation |
|---|---|
| Conflicting database changes | Maintain one approved shared schema |
| Duplicate Java models | Use approved common domain models |
| Git merge conflicts | Define file ownership and coordinate shared edits |
| Incompatible API implementations | Follow agreed REST contracts |
| Circular prerequisite relationships | Validate using graph algorithms |
| Incorrect recovery priority | Test the priority formula and heap ordering |
| Invalid study schedules | Validate hard scheduling constraints |
| Simulation modifies original data | Use independent scenario state |
| Stale simulation acceptance | Revalidate current data and schedule version |
| Private credentials exposed | Use ignored local configuration |
| Inconsistent frontend appearance | Reuse the common UI design system |
| Unequal individual contributions | Review workload and Git evidence |
| Incomplete viva preparation | Maintain individual development evidence |
| Excessive project scope | Prioritize approved coursework functionality |

Risks must be monitored throughout development.

---

## 23. Change Management

Any proposed change to a shared design component
must include:

1. Description of the proposed change.
2. Reason for the change.
3. Affected modules and developers.
4. Database or API compatibility implications.
5. Required testing.
6. Team agreement.
7. Updates to the corresponding documentation.

Minor feature-specific implementation changes may
be performed independently when they do not alter
shared contracts or approved project scope.

---

## 24. Phase 3 Verification Checklist

- [ ] System architecture reviewed.
- [ ] Entity relationship diagram reviewed.
- [ ] Relational schema reviewed.
- [ ] Data dictionary reviewed.
- [ ] Shared Java models reviewed.
- [ ] REST API contracts reviewed.
- [ ] Common UI/UX design reviewed.
- [ ] Algorithm design reviewed.
- [ ] Outstanding technical decisions resolved or assigned.
- [ ] Shared component ownership approved.
- [ ] Feature responsibilities confirmed.
- [ ] Research and requirement review completed.
- [ ] Design documents are consistent.
- [ ] Team approval recorded.

---

## 25. Team Design Approval

| Developer | Review Status | Approval Date |
|---|---|---|
| Methmal | Pending | Not recorded |
| Appu | Pending | Not recorded |
| Samarathunga | Pending | Not recorded |

Approval must be based on actual team review.

No approval should be recorded on behalf of
another developer without their confirmation.

---

## 26. Conclusion

The StudyRoute system design establishes the
shared architectural and technical foundation
for independent feature development.

The proposed database structure, Java domain
models, REST API contracts, UI/UX standards and
algorithm specifications support the development
of a unified academic planning application.

The defined feature boundaries preserve individual
development responsibilities while enabling shared
data and algorithm integration.

Following team review and resolution of outstanding
technical decisions, the project may proceed to
shared foundation implementation.

---

<div align="center">

**StudyRoute — System Design Specification**

Better Plans. Clearer Paths. Smarter Learning.

Programming, Data Structures and Algorithms

Higher National Diploma in Software Engineering

National Institute of Business Management

</div>
