# StudyRoute — Prerequisite-Aware Learning Route Generator

**Technical implementation and evaluation | Draft v1.1 | 28 November 2026**

- Project: StudyRoute — An Intelligent Study Planning and Learning Path Tool
- Coursework: Programming Data Structures and Algorithms (PDSA), NIBM HND Software Engineering
- Feature owner: Methmal
- Branch: `feature/route-generator`
- Status: Independently implemented and tested backend; verified interactive mock frontend; authenticated end-to-end integration pending.

## 1. Purpose and innovative contribution

Traditional task lists record what a student intends to study, but a chronological list alone does not model the academic dependencies between topics. The Route Generator represents topics as a directed graph, identifies prerequisites, rejects circular relationships, and generates a dependency-respecting study order based on recorded progress. Subject filtering also includes necessary ancestors from other subjects. It distinguishes topics that are ready now from topics included later in a future route, and identifies previously completed topics whose prerequisite chains are no longer satisfied.

The innovation is the combination of prerequisite-aware sequencing, progress-sensitive readiness, cross-subject dependency closure and cycle prevention within StudyRoute. Directed graphs and topological sorting themselves are established techniques; this is an application-level innovation, not a claim of a novel algorithm or a world-first product. The feature generates a valid learning order, not necessarily a shortest, fastest or globally optimal timetable.

## 2. Architecture and source organization

The application follows a modular monolith with one Spring Boot Maven project, MariaDB and an HTML/CSS/vanilla JavaScript frontend. The Maven project targets Java 25. The feature package is `com.studyroute.backend.features.routegenerator` inside `backend/src/main/java/`. Shared domain models are under `com.studyroute.backend.common.model`. Tests mirror the feature package inside `backend/src/test/java/`. Frontend source remains in the repository's `frontend/` directory.

```mermaid
flowchart TD
    UI[HTML CSS JavaScript frontend] --> API[REST controllers and DTOs]
    API --> S[Services and transaction boundaries]
    S --> A[Custom Java graph algorithms]
    S --> R[Spring JDBC repositories]
    R --> DB[(MariaDB studyroute)]
```

| Layer | Representative implementation |
|---|---|
| Algorithms | DirectedGraph, GraphBuilder, TopologicalSorter, CycleDetector, EligibilityAnalyzer, LearningRouteGenerator |
| Services | SubjectService, TopicService, TopicPrerequisiteService, LearningRouteService, RouteServiceException |
| Persistence | SubjectRepository, TopicRepository, TopicPrerequisiteRepository, RouteDataRepository, TopicProgressReadRepository |
| REST | SubjectController, TopicController, TopicPrerequisiteController, LearningRouteController, RouteApiDtos |
| Access protection | RouteSessionGuard, RouteApiSecurityConfig, RouteApiExceptionHandler |
| Frontend | subjects-topics.html, route-generator.html, route-live.html, shared styles and scripts, route-generator-api.js |

The mock workspace uses session-scoped fictional data and JavaScript graph processing for demonstration. It is not the authoritative PDSA implementation. The live workspace uses the actual Java REST client for read-only integration, rejects unauthenticated access, and never silently substitutes mock data.

## 3. Functional behavior

1. Manage subjects and topics with descriptions and estimated study duration.
2. Create and remove directed prerequisite relationships; reject invalid, duplicate and cyclic edges.
3. Generate a future learning order respecting prerequisites; optionally include completed topics.
4. Classify current study readiness using completion information and transitive prerequisites.
5. Include prerequisite ancestors outside selected subject scope while excluding unrelated topics.
6. Visualize graph relationships and inspect topic details; mock graph supports zoom, pan and fit-to-view.

Backend capabilities are implemented and tested independently. The interactive subject/topic/prerequisite operations and route generation have been verified in mock mode, not yet through an authenticated browser session. Shared progress-writing and login are outside this milestone.

## 4. Data structure selection and justification

The primary assessed data structure is a directed graph (a permitted coursework data structure). Vertices are topic identifiers; an edge A → B means A must be studied before B. The accepted persistent graph must remain acyclic. Candidate graphs can contain cycles for validation.

`DirectedGraph` explicitly maintains forward and reverse adjacency lists using `LinkedHashMap<Long, List<Long>>` with `ArrayList` neighbors. An in-degree map records incoming edges and a `HashSet<Edge>` detects duplicates. Supporting queues use `ArrayDeque`; hash-based sets support membership and visited tracking. Standard Java collections support the custom graph representation and algorithms, rather than replacing them with an external graph library.

| Alternative | Strength | Why it is not the primary representation |
|---|---|---|
| Array / ArrayList | Indexed access and simple ordered storage | A flat collection does not explicitly represent arbitrary dependencies; still useful as adjacency lists and output sequences. |
| Doubly linked list | Efficient insertion/deletion given a node; traversal in both directions | Naturally models a sequence, not many-to-many prerequisite relationships; arbitrary neighbor discovery would require additional structures. |
| Circular linked list | Repeating cycles | Repetition is not the prerequisite relation; cycles in learning dependencies must be rejected. |
| Stack | LIFO traversal; useful for DFS | Does not independently store the dependency network or produce an eligibility-aware ordering. |
| Queue | FIFO processing of ready vertices | Used by Kahn's algorithm and BFS, but does not itself model the graph. |
| Tree / binary tree | Hierarchical relationships | A topic can require multiple independent prerequisites; a rooted tree cannot represent this general DAG without duplication or extra edges. |
| BST / AVL / red-black tree | Search and ordered key operations | Key ordering is different from academic dependency ordering. Could index topics, but not replace the dependency graph. |
| Heap | Efficient priority-based selection | Could rank currently eligible topics, but alone cannot enforce prerequisites or detect cycles. The current feature does not optimize a priority score. |
| Adjacency matrix | Direct edge existence lookup, useful for dense graphs | Requires O(V²) space; adjacency lists store actual edges and support traversal in O(V + E). The edge set also supports expected constant-time duplicate checks. |

Forward and reverse adjacency lists duplicate edge references but make dependent and prerequisite traversal direct. The graph uses expected O(V + E) memory, rather than allocating a matrix for every possible topic pair. Hash-based complexity is expected/amortized, not an unconditional worst-case guarantee.

## 5. Algorithms and complexity

Let V be the number of topics, E the number of prerequisite relationships, and B the number of blocked topics. Complexity estimates below assume expected constant-time hash operations and amortized constant-time list/queue append. They exclude database I/O unless stated.

| Operation | Expected time | Additional space (excluding existing graph) |
|---|---|---|
| Build graph from vertices and edges | O(V + E) | O(V + E) graph storage |
| Add a candidate edge | O(1) amortized | O(1) amortized |
| Kahn topological sort | O(V + E) | O(V) auxiliary, plus transient neighbor copies |
| Cycle detection (delegates to Kahn) | O(V + E) | O(V) auxiliary, plus transient neighbor copies |
| Analyze readiness | O(V + E) | O(V) auxiliary, plus transient neighbor copies |
| Missing ancestors for one topic | O(V + E) | O(V) auxiliary, plus transient neighbor copies |
| Generate scoped learning route (core algorithm) | O(V + E) | O(V + E), including constructed graph |
| Validate candidate prerequisite and reconstruct cycle path when rejected | O(V + E) | O(V + E), including graph |
| Full LearningRouteService.generate | O((B + 1)(V + E)) upper bound for in-memory work | O(V + E + M), where M is the total missing-prerequisite IDs retained in the response |

Neighbor access returns defensive copies, so copying a neighborhood costs O(degree). Topological sorting and traversal still scan each edge at most a constant number of times per pass. Peak temporary copies fit within O(V) for this simple graph; total copying work across a pass is O(E). The service calls missing-ancestor analysis separately for every blocked topic, each of which also validates the graph. The resulting payload can contain O(V²) missing-prerequisite IDs in pathological cases. This is a potential optimization target; it is not included in the core benchmark.

### 5.1 Graph construction

`GraphBuilder.build` registers each topic, then inserts prerequisite edges. `DirectedGraph` rejects duplicate vertices, unknown endpoint IDs, self-loops and duplicate edges. Whole-graph cycle validation is intentionally separate so that a candidate can be tested before persistence.

### 5.2 Kahn's topological sorting and cycle detection

```text
Copy in-degree counts.
Enqueue every vertex whose in-degree is zero.
While the queue is nonempty:
    Remove the first vertex and append it to the output.
    For each dependent vertex:
        Decrement its working in-degree.
        If the count reaches zero, enqueue it.
If the output size differs from the vertex count, report a cycle.
Otherwise return the ordering.
```

A dependent can enter the queue only after all incoming prerequisite edges have been processed. Therefore every accepted ordering places prerequisite topics before their dependents. In a cyclic graph the cycle vertices cannot all reach zero in-degree; a processed prefix must not be returned as a valid full route. `CycleDetector` reuses `TopologicalSorter` instead of implementing a second independent algorithm. Iterative Kahn processing avoids recursive DFS stack depth risks on long chains. Multiple valid orders can exist; insertion/queue ordering determines ties, not an optimality objective.

### 5.3 Readiness and missing prerequisites

`EligibilityAnalyzer.analyze` processes topics in topological order. A topic's chain is satisfied only when each direct prerequisite is completed and its own prerequisite chain is satisfied. An incomplete topic becomes eligible only if that condition is true. Otherwise it is blocked. A completed topic with an unsatisfied chain is reported as inconsistent. Missing progress records are treated as incomplete; unknown completed IDs are rejected.

`getMissingPrerequisites` uses iterative breadth-first traversal over reverse adjacency lists and a visited set. It traverses completed ancestors too, in order to discover a reopened foundation. It reports incomplete ancestors without duplicates.

### 5.4 Scoped learning route generation

`LearningRouteGenerator.generate` builds and validates the entire graph, obtains the topological order and eligibility results, and selects topics by subject. A reverse queue traversal expands the scope to include every required ancestor, even from another subject. Finally, it filters the valid order to that scope and optionally omits completed topics. The route is a future sequence; membership does not mean every topic is ready immediately.

Example: Java Fundamentals → Loops → Arrays → Data Structures, with Java Fundamentals → SQL Fundamentals (another subject). If Java Fundamentals is completed, Loops and SQL Fundamentals can be ready concurrently, whereas Arrays and Data Structures remain blocked until their prerequisite chains are satisfied.

### 5.5 Transaction-safe cycle prevention

`TopicPrerequisiteService.create` runs under a Spring transaction at READ_COMMITTED isolation. It locks the student row through `SELECT student_id FROM students WHERE student_id = ? FOR UPDATE` before loading and changing the graph. It checks ownership and duplicates, validates the existing graph, inserts the candidate edge in memory, and checks for cycles again. If rejected, a forward BFS reconstructs a cycle witness for the new edge. Only a valid edge is inserted into MariaDB. Independent transactions modifying the same student's graph are serialized by the shared locking convention. Every graph-writing path, including future team integrations, must obey this convention; direct SQL writes could bypass multi-edge cycle validation.

`LearningRouteService` uses a read-only REPEATABLE_READ transaction for a consistent snapshot. The generated route is computed rather than stored as a separate persistent route table.

## 6. Database and API

`database/route-generator-schema.sql` is the provisional local schema, not the final integrated team schema. It creates five InnoDB tables: `students`, `subjects`, `topics`, `topic_prerequisites`, `topic_progress`. The shared student and progress tables require team agreement. The local database registered 27 constraints: five primary keys, eight foreign keys, six unique constraints and eight checks. Composite ownership keys prevent cross-student relationships; checks reject invalid durations, self-edges and inconsistent completion timestamps. Multi-edge acyclicity is enforced in Java, not by foreign keys. Spring JDBC uses parameterized queries.

All 21 route feature endpoints use the `/api/v1` prefix:

| Method | Path (relative to /api/v1) |
|---|---|
| GET, POST | `/subjects` |
| GET, PUT, DELETE | `/subjects/{subjectId}` |
| GET | `/topics` |
| GET, POST | `/subjects/{subjectId}/topics` |
| GET, PUT, DELETE | `/topics/{topicId}` |
| GET, POST | `/prerequisites` |
| GET | `/topics/{topicId}/prerequisites` |
| GET | `/topics/{topicId}/dependents` |
| DELETE | `/prerequisites/{prerequisiteTopicId}/{dependentTopicId}` |
| GET | `/learning-routes/graph` |
| POST | `/learning-routes/generate` |
| GET | `/learning-routes/eligible-topics` |
| GET | `/learning-routes/blocked-topics` |
| GET | `/learning-routes/validate` |

The provisional server-side session guard requires `studyroute.authenticatedStudentId` (Long), and for non-GET/HEAD requests a matching `X-CSRF-TOKEN` and session token `studyroute.csrfToken`. No public bypass is provided. The final shared authentication mechanism must be reconciled before merging. This provisional guard is not a claim of a complete security audit.

## 7. Verification evidence

Local Maven result reported on 28 November 2026: **57 tests, zero failures, zero errors, zero skipped; BUILD SUCCESS; 24.341 s total Maven time.** This covers the selected feature test classes, not every possible test in the group repository.

| Test class | Tests |
|---|---:|
| RouteGeneratorAlgorithmsTest | 20 |
| RouteGeneratorRepositoryTest | 6 |
| RouteGeneratorServiceTest | 8 |
| RouteGeneratorApiTest | 12 |
| RouteGeneratorAdvancedAlgorithmsTest | 7 |
| RouteGeneratorConcurrencyTest | 4 |
| Total | 57 |

Advanced tests include a 10,000-topic chain, dense graph of 79,800 edges, 30 seeded randomized DAGs, a large cycle with an independent component, disconnected components, cross-subject ancestors and reopened prerequisites. Four concurrency tests run five rounds each, covering opposite edges, duplicate edges, a three-edge cycle and independent edges. Tests validate stored outcomes, not just exceptions. These are finite scenarios rather than a proof of concurrency correctness for all possible workloads.

Postman checks on port 8081 confirmed `/api/test` 200, `/api/test/database` 200 and `/api/v1/subjects` 401 without authentication. Browser checks confirmed mock data creation, cross-page synchronization, invalid cycle rejection, valid prerequisite insertion, visualization and route generation. Graph control improvements were reported working by the developer. Live browser mode displayed the expected 401 state without mock records. Real authenticated browser CRUD and progress updates remain unverified.

## 8. Performance benchmark

`RouteGeneratorBenchmark.java` is a standalone exploratory in-memory benchmark, not a JUnit test or a full HTTP load test. Five topic counts, two edge patterns, four operations, eight warm-ups per operation/dataset, and twenty samples per operation/dataset produce 800 measured operations. The chain uses next-topic edges; the branching shape connects each topic to up to the next three topics. Both are acyclic, and the first quarter of the topics are marked complete. Fixtures are prepared before measurement, operation order rotates, `System.nanoTime()` measures elapsed time, and result validation occurs outside the timed interval.

Environment reported by the developer's terminal: Windows 11 amd64, Java 26.0.2 HotSpot 64-bit Server VM, eight logical processors, `-Xms128m -Xmx512m`. The Maven project targets Java 25; the benchmark runtime was Java 26.0.2. All 800 measured operations completed with result checks passed.

### 8.1 Observed median times (ms)

The following values are transcribed from the local benchmark terminal screenshot dated 28 November 2026. They are rounded to three decimals by the program.

| Shape | V | E | Build | Sort | Cycle detection (DAG) | Core route |
|---|---:|---:|---:|---:|---:|---:|
| Chain | 100 | 99 | 0.233 | 0.241 | 0.244 | 1.304 |
| Branching | 100 | 294 | 0.300 | 0.137 | 0.124 | 1.133 |
| Chain | 500 | 499 | 0.578 | 0.406 | 0.383 | 3.220 |
| Branching | 500 | 1,494 | 0.837 | 0.585 | 0.592 | 3.326 |
| Chain | 1,000 | 999 | 0.647 | 0.506 | 0.455 | 2.974 |
| Branching | 1,000 | 2,994 | 0.583 | 0.274 | 0.211 | 3.049 |
| Chain | 5,000 | 4,999 | 2.213 | 1.199 | 1.251 | 20.007 |
| Branching | 5,000 | 14,994 | 4.231 | 1.319 | 1.202 | 15.557 |
| Chain | 10,000 | 9,999 | 3.152 | 2.366 | 1.781 | 30.430 |
| Branching | 10,000 | 29,994 | 6.530 | 2.506 | 2.372 | 35.993 |

### 8.2 Interpretation and limitations

The largest measured branching case generated a valid core learning route in a median 35.993 ms. The chain case took 30.430 ms. The core generator includes graph construction, sorting, readiness analysis and scope closure; it does not measure the full service's per-blocked-topic missing-ancestor analysis. Results generally increase for larger graphs but not monotonically at small sizes, plausibly due to JVM warm-up/optimization, allocation, garbage collection and operating-system activity. These measurements do not prove asymptotic complexity, establish a production SLA or compare against alternative data structures experimentally. Memory use was not measured; JVM heap flags are not memory consumption results. Cycle detection times here measure acyclic inputs; cyclic correctness was separately tested.

The original summary and raw CSV files were generated locally as `route-generator-benchmark.csv` and `route-generator-benchmark-samples.csv` and the developer was instructed to preserve them in `docs/route-generator/benchmarks/`. Both original CSVs have now been supplied. All 800 raw observations and 40 groups were checked; recalculated medians, nearest-rank P95, minima and maxima matched the summary exactly. See the [detailed performance analysis](benchmarks/route-generator-performance-analysis.md) for full statistics, charts and limitations. At 10,000 topics the chain P95 was 48.253 ms and the branching P95 was 46.356 ms; these are empirical percentiles, not production latency guarantees.

## 9. Reproduction

From `C:\Projects\StudyRoute\backend`, with the local development MariaDB service running and the appropriate local database configuration (never use production records), run:

```powershell
.\mvnw.cmd clean "-Dtest=RouteGeneratorAlgorithmsTest,RouteGeneratorRepositoryTest,RouteGeneratorServiceTest,RouteGeneratorApiTest,RouteGeneratorAdvancedAlgorithmsTest,RouteGeneratorConcurrencyTest" test
```

Preserve existing benchmark CSV files outside `target` before using `clean`. To reproduce the standalone benchmark:

```powershell
.\mvnw.cmd test-compile
java -Xms128m -Xmx512m -cp "target/classes;target/test-classes" com.studyroute.backend.features.routegenerator.algorithm.RouteGeneratorBenchmark
```

Local same-origin development command (loopback only):

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081 --server.address=127.0.0.1 --spring.web.resources.static-locations=file:///C:/Projects/StudyRoute/frontend/"
```

Open `http://localhost:8081/pages/route-generator.html` for mock mode or `/pages/route-live.html` for the provisional read-only live workspace. This external static location is a temporary local hosting choice; portable deployment packaging remains a team task.

## 10. Remaining integration and review

- Confirm shared schema, authentication/session/CSRF contracts, ownership and V3.0 UI design with teammates.
- Connect live subject/topic/prerequisite mutations and Java route generation through the real login and CSRF mechanism.
- Integrate shared progress writing, including reopened prerequisites; never bypass ownership and locking rules.
- Complete authenticated HTTP and browser end-to-end testing, full group regression testing, and review database migration/deletion policies.
- Raw benchmark evidence has been analyzed. Optionally profile the complete service, including the per-blocked-topic work.
- Review the private feature branch against this document before opening a pull request; do not merge provisional shared changes without team approval.

## 11. Evidence basis

This draft uses the generated Java implementation files, SQL schema and benchmark source available in the development conversation, plus developer-provided local test and benchmark screenshots and status confirmations. The original summary and raw benchmark CSVs were also inspected for v1.1. It does not claim to have inspected the latest private GitHub branch. Review against the committed source before final coursework submission. No teammate implementation has been assumed complete.
