# Competitor Analysis

> Version: 0.1 | Status: Draft for team review | Baseline: approved StudyRoute proposal and NIBM PDSA coursework brief.

## 1. Comparison matrix

Evidence labels: **Documented** = described by the cited source; **Not established** = not established by the reviewed sources, not a confirmed absence. All hands-on tests remain pending.

| Tool | Documented strengths | Specific gap to investigate | Evidence |
|---|---|---|---|
| MyStudyLife | Academic timetable, homework, exams, revision planning | Explicit student-defined prerequisites and foundational debt analysis | [C1, C9] |
| Todoist | Task priorities, dates, deadlines | Topic-level dependency and confidence-based recovery | [C2, C3] |
| Google Calendar | Calendar task creation and organization | Academic prerequisite validation and revision prioritization | [C4] |
| Anki | Spaced repetition and review intervals | Whole-subject dependency and deadline-aware recovery scheduling | [C5] |
| roadmap.sh | Interactive learning roadmaps, resources, progress | Student academic deadlines and dependency-aware recovery scheduling | [C6] |
| Motion | Automatic scheduling based on duration, priority, deadline and availability | Explicit academic prerequisite graph plus isolated scenario comparison | [C7, C8] |

See [references.md](references.md) for source URLs. None of the gaps above is a verified absence.

## 2. Common test dataset

Example subject: Java. Topics: Fundamentals (60 min), Conditions (45 min), Loops (60 min), Arrays (90 min). Edges: Fundamentals → Conditions; Fundamentals → Loops; Conditions → Arrays; Loops → Arrays. Fundamentals complete, Conditions incomplete, Loops incomplete with low confidence, Arrays incomplete. An Arrays practice task is due Friday. Available: Monday–Thursday 60–90 min daily, with one simulated missed session. Use fictional data only.

## 3. Hands-on investigation plan

| Test | Responsible member | Procedure | Status |
|---|---|---|---|
| C-T01 | Methmal | In roadmap.sh and MyStudyLife, investigate whether a user can represent two prerequisites for one topic and enforce ordering or reject cycles. | Pending |
| C-T02 | Appu | In Todoist and Anki, investigate priority and revision features; test whether incomplete prerequisites and confidence can drive recovery for downstream topics. | Pending |
| C-T03 | Samarathunga | In Motion and Google Calendar, investigate missed sessions and reduced availability; test whether alternatives can be compared before replacing the original and whether prerequisites are enforced. | Pending |

Do not purchase subscriptions solely for these tests unless the team chooses to. Record access limitations and use official documentation if a feature cannot be tested.

## 4. Evidence template

For each attempt record tool/version or plan, date, tester, test ID, steps, expected behavior, actual observed behavior, screenshot path (if permitted), source URL, limitations and conclusion. Save anonymized screenshots under `docs/screenshots/` and link them here. Distinguish not tested, unavailable, documented and directly observed results.

## 5. StudyRoute acceptance comparison

- Route: all prerequisites appear before each dependent topic; a cycle is rejected.
- Debt: identify missing foundations and explain affected topics; highest-priority eligible recovery task is selected using the implemented min-heap.
- Simulation: missing a session or reducing time recalculates the plan within constraints, reports infeasible work and does not mutate saved data before explicit acceptance.

Do not mark these outcomes as passed until the software is implemented and tested.
