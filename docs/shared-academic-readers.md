# Shared academic reader contracts

Implementation of the first four internal data-access contracts in `shared-java-models.md`, section 18. These are Java dependency-injection interfaces, not additional REST endpoints. No schema changes.

| Interface | Available methods | Result semantics |
| --- | --- | --- |
| SubjectReader | findByStudentId(studentId), findById(studentId, subjectId) | Owned subjects only; absent/foreign ID is Optional.empty() |
| TopicReader | findByStudentId(studentId), findById(studentId, topicId), findBySubjectId(studentId, subjectId) | Owned topics only; absent/foreign ID is Optional.empty() or empty list |
| PrerequisiteReader | findByStudentId(studentId) | All owned edges, prerequisite -> dependent, including cross-subject edges |
| ProgressReader | getTopicProgress(studentId, topicId), findStoredByStudentId(studentId), findStoredBySubjectId(studentId, subjectId) | Single logical progress via ProgressService; bulk methods return persisted rows only |

## Usage and safety

Inject these interfaces into feature services through constructors. Obtain studentId from the authenticated server-side identity at the application boundary, never from an untrusted request property. Readers scope every query by owner; they are not an authentication mechanism. A missing stored progress row means NOT_STARTED with unknown (null) confidence and no completion timestamp. Do not fabricate a zero confidence or a timestamp. For bulk reads, index stored progress by topic ID and iterate the complete owned topic list. Avoid one query per topic.

For calculations requiring one consistent graph/progress snapshot, invoke the readers inside a service-level read-only REPEATABLE_READ transaction started at the feature boundary. Independently executed reader calls are not an atomic snapshot. Lists are immutable; copy before simulation or sorting if mutation is required. All graph writes remain with the Route Generator owner and follow the student-first locking convention. All progress updates go through ProgressService, not reader adapters. No internal HTTP calls are needed within the monolith.

## Ownership and integration

- Route Generator: consume shared progress and reconcile its provisional model/repository/API implementations during merge; preserve its graph algorithm and existing tests.
- Learning Debt Detector: use topics, prerequisites and progress alongside its own academic tasks and recovery logic.
- What-If Simulator: use shared academic readers and owner-provided route, task, recovery, availability and schedule contracts; simulations must not change live records without explicit acceptance.
- AcademicTaskReader, RecoveryActivityReader, AvailabilityReader and ScheduleReader are deferred to the relevant feature owners; do not create fake implementations or duplicate tables.

The three JDBC read adapters are temporary shared access implementations pending reconciliation with the Route Generator repositories. Keep a single authoritative write path; consolidate duplicate read SQL when the feature branches integrate. The ProgressReader adapter already delegates to the canonical shared service/repository.

Verification: compile on the shared foundation branch; run existing shared regression tests during final integration. Runtime verification of these new adapters and actual feature consumption remain pending.
