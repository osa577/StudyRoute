# What-If Study Route Simulator — Implementation Notes

> Owner: Samarathunga · Branch: `feature/what-if-simulator` · Requirements: FR-022–027, FR-048–058, NFR-012
> Status: implemented on the feature branch, pending team review. Not merged into `main`.

## 1. Scope delivered

| Area | Requirements | Where |
|---|---|---|
| Study availability (create, edit, delete, overlap rejection) | FR-022–024 | `StudyAvailabilityService`, `/api/v1/study-availability` |
| Daily/weekly schedule generation, activation, session status | FR-025–027 | `StudyScheduleService`, `/api/v1/study-schedules`, `/api/v1/study-sessions` |
| Scenarios: missed sessions, reduced/increased availability, deadline changes, combined | FR-048–053 | `SimulationService`, `/api/v1/simulations` |
| Prerequisite order, conflicts and deadline risks | FR-054–055 | `SchedulingEngine`, `ScheduleValidator` |
| Original vs simulated comparison | FR-056 | `ScheduleComparator` |
| Non-destructive simulation, atomic accept, discard | FR-057–058, NFR-012 | `SimulationService.accept/discard` |
| UI | §15 of ui-ux-design.md | `pages/study-planner.html`, `pages/what-if-simulator.html` |

No database changes: the five simulator tables in `database/schema.sql` are used as they are.

## 2. Package structure

```text
features/whatifsimulator/
├── algorithm/    pure Java, no Spring/JDBC: heap, availability, scheduling, validation, scenario, comparison
├── json/         strict reader/writer for changes_json and result_summary_json
├── model/        SimulationScenario, SimulationSession, ScenarioType, ScenarioStatus
├── integration/  AcademicTaskSource, RecoveryActivitySource (ports for the Debt Detector)
├── repository/   Spring JDBC, parameterized SQL, every query scoped by student_id
├── service/      business rules, transactions, student-level locking
├── dto/          request/response records
└── controller/   REST controllers + feature-scoped exception handler
common/model: StudyAvailability, StudySchedule, StudySession, ScheduleStatus, SessionStatus
common/contract: AvailabilityReader, ScheduleReader (read-only contracts for other features)
```

## 3. Algorithms

### 3.1 Binary min-heap (temporary)
`BinaryMinHeap` implements the agreed `MinPriorityQueue<T>` contract (array storage, sift-up/sift-down).
`insert`/`extractMin` O(log n), `peek` O(1). **It is a stand-in until the canonical Debt Detector heap is
merged**; then delete `MinPriorityQueue.java` and `BinaryMinHeap.java` and switch the import in `SchedulingEngine`.

### 3.2 Availability processing
Local periods (date + minutes, 1440 = 24:00) → UTC windows in the student's timezone, clipped to the
planning range, with blocked slots (hypothetically missed sessions) removed. Overlap check: sort + scan, O(P log P).

### 3.3 Priority keys (smaller = more urgent)
- Task: `(priorityLevel − 1) × 200` (1 Critical → 0 … 5 Very Low → 800)
- Recovery item: the Debt Detector's priority key (0–1000)
- Topic: `700 − min(200, 40 × direct dependents)` — foundations that unlock more topics go first
- Deadline urgency, recalculated at every selection: slack = minutes to deadline − remaining work;
  slack ≤ 0 → −400, ≤ 1 day → −300, ≤ 3 days → −200, ≤ 7 days → −100
- Ties: earlier deadline, no deadline last, activity type, lower id (deterministic)

### 3.4 Constraint-aware greedy scheduling (`SchedulingEngine`)
Walks the windows chronologically. At each time point it inserts every **eligible** activity into the min-heap and
extracts the most urgent one. Eligible = remaining work, every prerequisite topic actually completed or *projected*
complete (its whole remaining workload already scheduled to end at or before now), and deadline not passed.
Session length = min(remaining, rest of window, time to deadline); chunks shorter than 15 minutes are skipped unless
less work remains. Non-preferred windows are only used for deadline work, or when later preferred time cannot absorb
all remaining work. Leftover work is returned as an unscheduled activity with a reason
(`PREREQUISITE_BLOCKED`, `DEADLINE_CONFLICT`, `INSUFFICIENT_AVAILABILITY`) — never dropped silently.

Complexity: each selection either creates a session (≤ S + W steps) or excludes an activity from the current window
(≤ A per window); each step builds a heap in O(A log A). Total O((S + W·A)·(A log A + P)) time, O(A + S) space.
Heuristic, not globally optimal.

### 3.5 Validation (`ScheduleValidator`)
Independent check of hard constraints: no overlaps, inside availability, deadlines, no over-scheduling,
prerequisites fully scheduled before dependents. Run after every generation, before activation and before acceptance.

### 3.6 Scenario state and comparison
`ScenarioProcessor` copies the real inputs and applies changes to the copies only (immutable records, new lists).
Missed work needs no special case: only COMPLETED sessions give credit, so missed work returns to the remaining workload.
`ScheduleComparator` pairs original and simulated sessions per activity in time order:
same time = UNCHANGED, different = RESCHEDULED, extra = ADDED / REMOVED. O(S log S).

### 3.7 Stale detection and atomic acceptance
At generation a SHA-256 fingerprint of the *real* inputs (activities, remaining minutes, deadlines, prerequisites,
completed topics, availability, base sessions, schedule version) is stored. `accept` locks the student row,
checks scenario status, base version, recomputes the fingerprint, rejects sessions that already started and revalidates
all proposed sessions. Any mismatch → `409 STALE_SIMULATION`. Then, in one transaction: apply confirmed changes,
create the revised ACTIVE schedule, archive the previous one (kept as history), mark the scenario ACCEPTED.

## 4. API notes and additions to the contract

All endpoints of sections 17–19 are implemented with the shared envelope and error codes. Additions (backward-compatible):
- Session responses include `activityType`, `activityTitle`, `durationMinutes`.
- Generation responses include `scheduledMinutes`; unscheduled activities and warnings are objects with codes.
- Comparison includes `unchangedSessions`, `unscheduledMinutes`, per-session `changes`, `unscheduledActivities`, `applied`.
- `GET /study-schedules/active` returns `data: null` when no schedule is active.
- `GET /study-availability` without `from`/`to` returns all periods; with them the range is limited to 366 days.
- Schedules span at most 31 days. Session MISSED/COMPLETED is allowed only after the session started.

## 5. Integration status

| Dependency | Status | Behaviour now |
|---|---|---|
| Topics, prerequisites, progress | Shared readers on `main` | Used |
| Academic tasks (Appu) | Not on `main` | `INTEGRATION_PENDING` warning; deadline scenarios rejected with a clear message |
| Recovery items (Appu) | Not on `main` | `INTEGRATION_PENDING` warning |
| Canonical min-heap (Appu) | Not on `main` | Temporary `BinaryMinHeap` behind the agreed interface |
| Shared navigation | `global.js` | Two live links added (Study Calendar, What-If Simulator) — needs team review |

To integrate tasks/recovery, add a `@Component` implementing `AcademicTaskSource` / `RecoveryActivitySource` that
delegates to the Debt Detector service. No other simulator code changes.

Team decision (29 Nov 2026): temporary implementations are accepted for feature development and **must be connected
to Appu's real implementations during final integration**. Search the code for `INTEGRATION-TODO` to find every point.

Final integration checklist:
1. Switch `SchedulingEngine` to the canonical heap; delete `MinPriorityQueue.java` and `BinaryMinHeap.java`.
2. Add the `AcademicTaskSource` and `RecoveryActivitySource` adapters; confirm the `INTEGRATION_PENDING` warnings disappear.
3. Re-test deadline scenarios (now possible) and acceptance of deadline changes.
4. Merge `global.js` navigation with the team leader's version (Subjects & Topics, Learning Route, account features).
5. `pom.xml` blank-line fix is identical to the team leader's fix; keep one copy when merging.

## 6. Tests

`backend/src/test/java/com/studyroute/backend/features/whatifsimulator/`
- `algorithm/` — heap, availability, engine, validator, end-to-end scenario simulations
- `json/` — codec round trips and rejection of malformed/tampered JSON
- `service/SimulatorServicesTest` — availability, scheduling and full what-if lifecycle on in-memory data (no database), including
  "generate and discard never change real data", stale acceptance, ownership isolation
- `service/SimulatorApiTest` — real controllers + shared security over HTTP (MockMvc): 401 without login,
  403 without CSRF, validation/conflict error envelopes, full create → generate → accept flow, discard, ownership 404

### 6.1 Automated test results

Run: `.\mvnw.cmd clean verify` on 30 Nov 2026 (Windows, local MariaDB via XAMPP) — **BUILD SUCCESS**.

| Test class | Tests | Result |
|---|---:|---|
| `AvailabilityProcessorTest` | 7 | Passed |
| `BinaryMinHeapTest` | 4 | Passed |
| `ScenarioSimulationTest` | 5 | Passed |
| `ScheduleValidatorTest` | 7 | Passed |
| `SchedulingEngineTest` | 12 | Passed |
| `ScenarioJsonCodecTest` | 4 | Passed |
| `SimulatorServicesTest` | 14 | Passed |
| `SimulatorApiTest` | 5 | Passed |
| **What-If Simulator total** | **58** | **0 failures, 0 errors** |
| Whole project (all features) | 118 | 0 failures, 0 errors, 0 skipped |

### 6.2 Manual browser tests

Local test data: one fictional subject with five topics and prerequisites
(Java Fundamentals → OOP / Arrays → Linked Lists, Arrays → Sorting), availability 18:00–21:00 on 1–3 Dec 2026.

| # | Scenario | Expected result | Result |
|---|---|---|---|
| M1 | Add availability; add an overlapping period | Saved; overlap rejected with a message | ☐ |
| M2 | Generate a draft schedule | Sessions created; prerequisites before dependents; integration-pending notes shown | ☐ |
| M3 | Activate the draft | Status Active; any previous active schedule archived | ☐ |
| M4 | Missed-session scenario → run simulation | Comparison shown with "Preview only" banner; affected sessions rescheduled | ☐ |
| M5 | Discard the scenario | Status Discarded; original schedule unchanged | ☐ |
| M6 | Reduced-availability scenario → accept with confirmation | New active schedule; old one archived; availability updated | ☐ |
| M7 | Accept without ticking confirmation | Accept button stays disabled | ☐ |

Tick each row (☑) after checking it in the browser. Screenshots: `docs/screenshots/what-if-simulator/`.
