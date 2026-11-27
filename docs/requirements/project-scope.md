# StudyRoute Project Scope

> Version: 0.1 | Status: Draft for team review | Baseline: approved StudyRoute proposal and NIBM PDSA coursework brief.

## 1. Project baseline

StudyRoute – An Intelligent Study Planning and Learning Path Tool is a web-based academic planning application for the NIBM HND Software Engineering PDSA coursework (batch 26.1P). The team leader confirms proposal approval and completion of team environment setup. Refer to [P1] and [B1] in [references.md](../research/references.md).

The proposal covers three innovations: Prerequisite-Aware Learning Route Generator, Learning Debt Detector and Recovery Planner, and What-If Study Route Simulator. The detailed implementation and supporting modules are team design choices; they must serve these approved goals.

## 2. Problem and intended users

Students may struggle to manage academic work, order topics according to dependencies, prioritize deadlines and recover from missed sessions. The intended user is a student managing their own academic subjects and study plan. The tool recommends plans, not guaranteed learning outcomes.

## 3. Approved input, processing and output baseline

| Input | Processing | Expected output |
|---|---|---|
| Student and subject details; topics and prerequisites | Organize academic data; build directed adjacency-list graph; validate cycles; topologically order topics | Recommended learning pathways |
| Assignment/exam deadlines; priorities; estimated durations | Prioritize tasks with min-heap | Prioritized tasks and upcoming deadlines |
| Completion status and self-assessed confidence | Identify incomplete foundational topics and recommend revision; update progress | Incomplete topics, suggested revision and subject-wise/overall progress summaries |
| Available hours; preferred times; academic activities and deadlines | Build daily/weekly plan; recalculate for missed sessions and changed time | Personalized daily/weekly and alternative schedules |

See [functional requirements](functional-requirements.md) for detailed traceability. Confidence is self-reported, not objective mastery.

## 4. Data structures and algorithms

Primary: directed graph with adjacency list (topics = vertices, prerequisite relationships = edges). Kahn's topological sorting and cycle detection are proposed implementations. Supporting: custom binary min-heap for urgency/importance-based task priority, with deterministic ties. BFS/DFS may support dependency impact. Implement algorithm logic in Java; standard collections may support storage, but do not delegate the core graph ordering or heap operations entirely to library implementations.

No additional data structure or shortest-path algorithm is introduced solely to inflate scope. The brief requires at least one permitted structure; graph and heap are explicitly selected in the proposal.

## 5. Technology baseline

| Layer | Technology |
|---|---|
| Frontend | HTML5, CSS3, JavaScript; VS Code |
| Backend | Java target 25, Spring Boot 4.2.0 as configured in existing project, Spring MVC, Spring JDBC, Maven Wrapper; NetBeans |
| Database | Local MariaDB via XAMPP MySQL service; MariaDB Connector/J; SQLTools |
| Collaboration and testing | Git, GitHub, GitHub Desktop, Postman, Java tests |

The existing `pom.xml` is authoritative for actual dependency versions. No PHP, phpMyAdmin or separately generated backend is needed. Keep secrets in ignored local configuration. The application is currently a tested project foundation, not a completed product.

## 6. In-scope supporting features

Student profile and authentication, subjects, topics, dependencies, tasks, deadlines, availability, study sessions, confidence and completion records, dashboard and progress summaries. Login, graphical dependency display and scenario acceptance are proposed supporting design choices rather than explicit coursework mandates.

## 7. Out of scope for initial submission

Generative AI APIs/chatbots, automatic syllabus extraction, examination delivery and grading, teacher/admin portals, payments, native mobile apps and external calendar synchronization. Responsive web design remains in scope. Do not introduce these without an agreed scope change.

## 8. Deliverables and assessment alignment

| Deliverable | Evidence |
|---|---|
| Working software | Source, necessary resources, reproducible setup/build/run instructions and executable where applicable |
| Research | Credible literature and comparison of existing tools; justification of innovations |
| Algorithm implementation | Custom graph/heap, correctness tests, complexity analysis and demonstrations |
| Testing | Functional, algorithm, database/API, usability and integration evidence |
| Individual contribution | Meaningful authored commits, feature ownership, implementation understanding and viva |
| Individual reflective report | Required 15-section order, cover page, APA 7, Times New Roman 12 pt body, 14 pt bold headings, 1.5 line spacing, maximum five pages excluding cover and references |

Software GitHub link and individual PDF reports are submitted on LMS as specified in [B1]. Ensure assessors can access the private repository using the lecturer's instructions. Verify actual deadline with lecturer/LMS; the supplied brief lists November 20, 2026 at 11 PM as hand-out date/time, already past, and no extension is established here. Internal Markdown files are not the final report.

## 9. Phase 2 exit criteria

- [x] Approved proposal confirmed by team leader.
- [x] Team development environments confirmed by team leader.
- [x] Draft research, competitor analysis and references prepared.
- [x] Draft 65 functional and 20 non-functional requirements prepared.
- [x] Correct three feature owners recorded.
- [ ] Members review requirements, scope and research gaps; record changes and agreement.
- [ ] Complete competitor checks where accessible, or document limitations; revise claims based on evidence.
- [ ] Commit approved internal documents to `main` and synchronize feature branches.

Next phase: shared system design — canonical ERD/schema, models, API contracts, algorithms, UI shell, common component ownership and test fixtures. Database changes and implementation are not part of this document pack.
