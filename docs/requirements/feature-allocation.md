# Feature Allocation and Integration Boundaries

> Version: 0.1 | Status: Draft for team review | Baseline: approved StudyRoute proposal and NIBM PDSA coursework brief.

## 1. Team ownership (confirmed)

| Member | Student ID | Complete innovative feature | Git branch | Java feature package |
|---|---|---|---|---|
| A D O Methmal (team leader) | COHNDSE261P-004 | Prerequisite-Aware Learning Route Generator | `feature/route-generator` | `features.routegenerator` |
| H D K N Appu | COHNDSE261P-013 | Learning Debt Detector and Recovery Planner | `feature/debt-detector` | `features.debtdetector` |
| H L H D Samarathunga | COHNDSE261P-007 | What-If Study Route Simulator | `feature/what-if-simulator` | `features.whatifsimulator` |

Each member owns the frontend, REST API, Java service and algorithm logic, persistence integration, tests and documentation of the assigned feature. No member is assigned only frontend, database or QA.

## 2. Feature boundaries (proposed for team review)

### Methmal — FR-006–013, FR-028–037

- Own subject/topic management, prerequisite relationships and topic completion/confidence inputs.
- Implement the directed adjacency-list graph, Kahn topological sort, cycle validation, route generation and blocked-topic explanations.
- Provide a read-only graph/progress snapshot for the other features; do not implement their recovery or scheduling logic.
- Demonstrate the primary data structure using multi-prerequisite, cycle, completed-topic and disconnected-graph test cases.

### Appu — FR-014–021, FR-038–047

- Own academic task/deadline management and recovery recommendations.
- Implement dependency-impact traversal and a custom binary min-heap. Agree priority scoring and tie-breaking; only eligible tasks can be selected.
- Consume graph/progress data and expose a prioritized recovery result. Do not redefine canonical prerequisites or build a separate scheduling engine.
- Demonstrate incomplete foundational topics, confidence-based suggestions, impact tracing and heap invariant/extraction tests.

### Samarathunga — FR-022–027, FR-048–058

- Own availability, study sessions, daily/weekly scheduling and what-if comparisons.
- Implement constraint-aware schedule generation, independent scenario snapshots, missed-session handling and comparison/acceptance logic.
- Consume the common graph, academic tasks and priority logic. Use agreed shared algorithm interfaces or temporary test fixtures while others develop.
- Demonstrate reduced availability, missed sessions, deadline risk, prerequisite order and non-destructive discard.

## 3. Shared responsibilities — FR-001–005 and FR-059–065

| Shared component | Proposed coordination |
|---|---|
| Authentication / student profile | Agree the model and security interface together; assign a named implementation owner before coding. |
| Dashboard | Each member provides their feature's summary; assign one named layout/integration owner. |
| Shared models, database schema and API | Agree jointly before parallel feature development; one coordinated schema change at a time. |
| Common styles and navigation | Agree a shared UI shell; do not overwrite common assets without coordination. |
| Sample data and test fixtures | Agree a shared dataset, with isolated per-feature tests. |

Shared component owners are intentionally not invented. Confirm them in Phase 3. Every member must still make a substantial individual algorithmic contribution and understand the overall application.

## 4. Integration rules

- Single canonical student, subject, topic, prerequisite, progress, task, availability and session model. Exact schema and API signatures are Phase 3 deliverables.
- Graph direction: prerequisite → dependent topic. All features interpret completion, confidence, priorities and time units consistently.
- One canonical graph implementation and one canonical heap implementation; reuse rather than create divergent copies. Develop with interfaces and fixtures until dependencies merge.
- Schedule generation must respect availability, dependencies and deadlines; report impossible constraints. Simulation does not change persistent data until acceptance, and acceptance revalidates against current data.
- Use feature branches for individual changes and pull requests for integration; sync `main` before starting shared changes. No new branch protection policy is assumed.
- Shared foundations are merged into `main` before substantial feature-specific implementation; each developer merges the updated `main` into their feature branch.

## 5. Individual assessment evidence

The official brief allocates 45/100 marks to individual contribution and effort. Each member should retain meaningful commits, pull requests, algorithm pseudocode, complexity reasoning, test results, screenshots and genuine reflection notes. Keep evidence under the existing `docs/` and `tests/` directories as appropriate, excluding secrets and real personal data. All three members must be able to explain the overall tool and their own implementation at the viva.

## 6. Review record

- [ ] Methmal reviews scope and boundaries.
- [ ] Appu reviews scope and boundaries.
- [ ] Samarathunga reviews scope and boundaries.
- [ ] Shared component ownership and interfaces assigned in Phase 3.
