# Functional Requirements

> Version: 0.1 | Status: Draft for team review | Baseline: approved StudyRoute proposal and NIBM PDSA coursework brief.

## Conventions

All 65 IDs preserve the Phase 2 draft numbering. They are proposed requirements derived from [P1](../research/references.md) and the quality expectations of [B1](../research/references.md), not 65 separate NIBM mandates. Shared supporting features are design choices. Owner means primary implementation responsibility, not exclusive knowledge. See [feature allocation](feature-allocation.md).

## Requirements and acceptance criteria

### Student management

Primary owner: **Shared**.

| ID | Requirement | Acceptance criterion |
|---|---|---|
| FR-001 | Register a student account | Valid account created; duplicate identifier rejected. |
| FR-002 | Authenticate students | Correct credentials succeed; incorrect credentials fail. |
| FR-003 | Manage student profile information | Valid changes persist. |
| FR-004 | Maintain personalized academic data | A student cannot access another student’s records. |
| FR-005 | Allow students to log out securely | Session or token is invalidated as appropriate. |

### Subject and topic management

Primary owner: **Methmal**.

| ID | Requirement | Acceptance criterion |
|---|---|---|
| FR-006 | Add new academic subjects | Subject appears in the student’s list. |
| FR-007 | Update and delete subjects | Changes persist; dependent records handled safely. |
| FR-008 | Create learning topics under subjects | Topic linked to an existing owned subject. |
| FR-009 | Update and delete learning topics | Changes persist; dependencies remain consistent. |
| FR-010 | Define topic prerequisite relationships | Valid directed edges saved; invalid edges rejected. |
| FR-011 | Specify estimated learning durations | Positive integer minutes accepted. |
| FR-012 | Record topic completion status | Completion changes persist and affect eligibility. |
| FR-013 | Record self-assessed confidence levels | Valid scale accepted; missing confidence remains unknown. |

### Academic task management

Primary owner: **Appu**.

| ID | Requirement | Acceptance criterion |
|---|---|---|
| FR-014 | Create academic tasks | Valid task is saved. |
| FR-015 | Record assignment deadlines | Assignment due date/time is retained. |
| FR-016 | Record examination deadlines | Exam due date/time is retained. |
| FR-017 | Assign task priorities | Valid priority levels are persisted. |
| FR-018 | Specify estimated task durations | Positive duration in minutes accepted. |
| FR-019 | Update and delete academic tasks | Changes persist; linked schedules handled safely. |
| FR-020 | Track completed and pending tasks | Status is reflected in task list. |
| FR-021 | Display upcoming deadlines | Pending tasks shown in deadline order with overdue status. |

### Study availability management

Primary owner: **Samarathunga**.

| ID | Requirement | Acceptance criterion |
|---|---|---|
| FR-022 | Specify available study hours | Valid availability intervals persist. |
| FR-023 | Define preferred study times | Preferences saved separately from hard availability. |
| FR-024 | Update study availability | Changes reflected in subsequent scheduling. |
| FR-025 | Generate personalized daily schedules | Sessions fit the requested day or unscheduled work is reported. |
| FR-026 | Generate personalized weekly schedules | Sessions fit the requested week or unscheduled work is reported. |
| FR-027 | Prevent overlapping study sessions | Generated sessions never overlap. |

### Prerequisite-Aware Learning Route Generator

Primary owner: **Methmal**.

| ID | Requirement | Acceptance criterion |
|---|---|---|
| FR-028 | Construct a directed graph of learning topics | Each topic and prerequisite edge is represented. |
| FR-029 | Represent relationships using an adjacency list | Outgoing neighbors are correctly returned for each vertex. |
| FR-030 | Validate prerequisite relationships | Reject self-loops, duplicates and invalid topic IDs. |
| FR-031 | Detect circular prerequisite relationships | Cyclic changes are rejected without persistence. |
| FR-032 | Generate learning sequences using topological sorting | For every edge, prerequisite precedes dependent in the full ordering. |
| FR-033 | Identify topics eligible for immediate learning | Only incomplete topics with satisfied prerequisites are returned. |
| FR-034 | Consider completed topics in route generation | Completed topics are not recommended as new study work; inconsistent completion flagged. |
| FR-035 | Display prerequisite relationships visually | Nodes and directed edges are shown with readable labels. |
| FR-036 | Explain why particular topics are blocked | Missing prerequisites are listed for blocked topics. |
| FR-037 | Recalculate routes when progress changes | New route reflects updated completion status. |

### Learning Debt Detector and Recovery Planner

Primary owner: **Appu**.

| ID | Requirement | Acceptance criterion |
|---|---|---|
| FR-038 | Identify incomplete foundational topics | Incomplete ancestors of target topics are reported. |
| FR-039 | Identify potentially weak topics using confidence | Low confidence triggers a revision suggestion, not a mastery diagnosis. |
| FR-040 | Identify dependent topics affected by learning debt | Reachable dependent topics are listed without duplication. |
| FR-041 | Calculate recovery priorities | Same inputs produce a reproducible ordering. |
| FR-042 | Consider urgency, importance and dependency impact | Priority explanation includes all agreed criteria. |
| FR-043 | Implement a binary min-heap for prioritization | Insertion, peek and extraction preserve heap invariant. |
| FR-044 | Generate prioritized recovery tasks | Eligible tasks extracted in ascending priority key order. |
| FR-045 | Recommend revision activities | Each flagged topic has an actionable suggestion. |
| FR-046 | Generate prerequisite-aware recovery plans | Blocked tasks are not placed before required foundations. |
| FR-047 | Update recovery recommendations based on progress | Completed/reassessed items are reflected on regeneration. |

### What-If Study Route Simulator

Primary owner: **Samarathunga**.

| ID | Requirement | Acceptance criterion |
|---|---|---|
| FR-048 | Create hypothetical study scenarios | Scenario uses a separate snapshot of relevant inputs. |
| FR-049 | Simulate missed study sessions | Missed unfinished work is eligible for rescheduling. |
| FR-050 | Simulate increased study availability | Extra slots are considered. |
| FR-051 | Simulate reduced study availability | Unavailable slots are not used. |
| FR-052 | Simulate changes to academic deadlines | Recalculation uses hypothetical deadlines only. |
| FR-053 | Recalculate alternative study schedules | New plan contains feasible slots or explicit unscheduled tasks. |
| FR-054 | Preserve prerequisites during recalculation | Dependent study cannot precede required foundation completion. |
| FR-055 | Identify scheduling conflicts and deadline risks | Impossible constraints are visibly reported. |
| FR-056 | Compare original and simulated schedules | Show changed sessions, remaining work and deadline risks. |
| FR-057 | Preserve original data during simulation | Persisted plan and inputs are unchanged until acceptance. |
| FR-058 | Allow students to accept or discard simulated schedules | Discard makes no changes; accept validates and applies atomically. |

### Dashboard and progress monitoring

Primary owner: **Shared**.

| ID | Requirement | Acceptance criterion |
|---|---|---|
| FR-059 | Display overall learning progress | Completed/total topic count correctly summarized; empty state defined. |
| FR-060 | Display subject-wise progress | Each subject shows correct completion counts. |
| FR-061 | Display upcoming study sessions | Future planned sessions appear chronologically. |
| FR-062 | Display incomplete academic activities | Pending and missed activities are visible. |
| FR-063 | Display learning debt summaries | Dashboard reads latest calculated debt results. |
| FR-064 | Display recommended learning routes | Dashboard shows current route or clear empty/error state. |
| FR-065 | Update progress summaries after completing activities | Completion changes update displayed counts. |

## Proposal traceability

| Proposal input/output or processing | Requirements |
|---|---|
| Student and subject details | FR-001–009 |
| Topics and prerequisites | FR-008–013, FR-028–037 |
| Deadlines, priorities, estimated durations | FR-011, FR-014–021, FR-041–044 |
| Available hours and preferred times | FR-022–027, FR-050–051 |
| Completion and confidence | FR-012–013, FR-020, FR-034, FR-038–039, FR-047, FR-065 |
| Directed graph, topological sorting, cycle detection | FR-028–032 |
| Min-heap task prioritization | FR-041–044 |
| Learning pathway and revision | FR-032–037, FR-038–047 |
| Daily and weekly schedules, alternative schedules | FR-025–027, FR-048–058 |
| Prioritized tasks and deadlines | FR-021, FR-041–046, FR-055 |
| Progress summaries | FR-059–065 |

## Decisions for Phase 3

Agree exact confidence scale, priority ordering and formula, time zone and schedule granularity, topic completion consistency, task/topic relationships, whether tasks may be split, deletion rules, API contracts and shared ownership. The scheduling algorithm must report infeasibility instead of silently dropping work. Each requirement starts as planned; link evidence when implemented.
