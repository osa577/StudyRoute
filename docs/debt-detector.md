# StudyRoute — Learning Debt Detector and Recovery Planner

## 1. Project Information

- Project: StudyRoute
- Full Title: An Intelligent Study Planning and Learning Path Tool
- Institution: NIBM
- Programme: HND in Software Engineering
- Module: Programming Data Structures and Algorithms (PDSA)
- Developer: Appu
- Branch: feature/debt-detector

## 2. Feature Overview

The Learning Debt Detector and Recovery Planner identifies
learning gaps, incomplete foundational topics and low-confidence
learning areas that may negatively affect academic progress.

The feature analyzes academic deadlines, prerequisite
relationships, topic completion and confidence levels to
generate prioritized recovery recommendations.

## 3. Objectives

- Detect incomplete foundational knowledge.
- Identify low-confidence learning topics.
- Analyze downstream dependency impact.
- Manage academic tasks and deadlines.
- Prioritize recovery activities.
- Generate personalized recovery plans.
- Prevent activities from overriding incomplete prerequisites.

## 4. Innovative Contribution

Traditional study planners mainly prioritize activities
according to deadlines and manually assigned importance.

StudyRoute combines deadline urgency, academic importance,
dependency impact and learning confidence to identify
important recovery activities.

The system identifies how incomplete foundational knowledge
affects other learning topics.

Recovery priority and prerequisite eligibility are evaluated
separately. Therefore, an activity with a high priority
cannot override an incomplete prerequisite.

## 5. Technologies Used

### Backend

- Java
- Spring Boot
- Maven
- Spring JDBC
- Spring Security

### Frontend

- HTML5
- CSS3
- JavaScript
- StudyRoute Master UI V3.0

### Database

- MariaDB
- XAMPP
- phpMyAdmin

### Development and Testing Tools

- Apache NetBeans
- Visual Studio Code
- Postman
- JUnit
- Mockito
- GitHub Desktop
- GitHub

## 6. System Architecture

The feature follows a layered software architecture:

Frontend
    |
REST API Controllers
    |
Service Layer
    |
Algorithms and Data Structures
    |
Repository Layer
    |
MariaDB Database

### Controller Layer

Handles HTTP requests, API responses and request validation.

### Service Layer

Coordinates business logic, authorization, validation,
transactions and recovery plan management.

### Algorithm Layer

Implements the custom Binary Min-Heap, dependency traversal,
learning debt detection and priority calculations.

### Repository Layer

Handles database operations using parameterized JDBC queries.

### Model and DTO Layer

Represents domain objects and API request and response data.

## 7. Implemented Functionalities

### 7.1 Academic Task Management

- Create academic tasks.
- Edit academic tasks.
- Delete academic tasks.
- Update task status.
- Monitor deadlines.
- Filter upcoming and overdue tasks.
- Display heap-based priority ordering.

Supported task types:

- ASSIGNMENT
- EXAMINATION
- STUDY
- REVISION
- OTHER

Supported task statuses:

- PENDING
- IN_PROGRESS
- COMPLETED
- CANCELLED

### 7.2 Learning Debt Detection

Detects incomplete foundational topics and known confidence
levels below 60 percent.

Debt reasons:

- INCOMPLETE_FOUNDATION
- LOW_CONFIDENCE

Unknown confidence is not treated as zero confidence.

### 7.3 Dependency Impact Analysis

Uses Breadth-First Search to identify unique downstream
topics affected by incomplete foundational knowledge.

### 7.4 Recovery Priority Calculation

Calculates recovery importance using weighted academic
and learning-related factors.

### 7.5 Recovery Plan Generation

Generates two types of recovery activities:

- COMPLETE_TOPIC
- REVISE_TOPIC

Each activity contains topic information, priority,
estimated duration, recommendations and eligibility.

### 7.6 Recovery Plan Management

- Generate recovery plans.
- Retrieve saved recovery plans.
- Activate recovery plans.
- Update recovery activity status.
- Complete recovery plans.
- Archive recovery plans.
- Recalculate recovery plans.

Recalculation creates a new draft without overwriting
the original recovery plan.

Completing a recovery activity does not automatically
update topic mastery.

## 8. Primary Data Structure — Binary Min-Heap

The primary data structure is a custom array-based
Binary Min-Heap.

A comparator determines the relative priority of
stored elements.

The Java built-in PriorityQueue is not used as a
replacement for the custom heap implementation.

### Supported Operations

- insert()
- extractMin()
- peek()
- heapify()
- size()
- isEmpty()

### Array Representation

For a zero-based array:

Parent index = (i - 1) / 2, using integer division.

Left child index = 2i + 1

Right child index = 2i + 2

### Heap Property

Every parent has a priority less than or equal to its
children according to the comparator.

The minimum-priority element is stored at the root.

### Time Complexity

| Operation | Time Complexity |
|---|---|
| Insert | O(log n) amortized |
| Extract minimum | O(log n) |
| Peek | O(1) |
| Heapify | O(n) |
| Size | O(1) |
| Empty check | O(1) |

Extracting all elements in priority order requires
O(n log n) time.

The heap requires O(n) storage space.

## 9. Data Structure Justification

### Binary Min-Heap vs Unsorted Array

An unsorted array requires O(n) time to locate its
minimum element.

A Binary Min-Heap provides O(1) minimum inspection
and O(log n) minimum extraction.

### Binary Min-Heap vs Sorted Linked List

A sorted linked list generally requires O(n) time
to locate the correct insertion position.

A Binary Min-Heap provides logarithmic insertion
while maintaining access to the minimum element.

### Binary Min-Heap vs Stack

A stack follows Last-In, First-Out ordering.

This is unsuitable because academic recovery priorities
are determined by learning conditions rather than
insertion order.

### Binary Min-Heap vs Queue

A standard queue follows First-In, First-Out ordering.

Recovery activities require weighted priority ordering
rather than arrival order.

### Binary Min-Heap vs Binary Search Tree

An unbalanced Binary Search Tree may degrade to O(n)
time for insertion and searching.

A Binary Min-Heap maintains a complete binary tree
structure and predictable logarithmic heap operations.

### Binary Min-Heap vs AVL Tree

An AVL Tree provides logarithmic insertion, deletion
and searching.

However, the recovery planner primarily requires
repeated access to the highest-priority activity.

A Binary Min-Heap provides a simpler implementation
without maintaining a fully ordered search tree.

### Binary Min-Heap vs Graph

Graphs represent prerequisite relationships between
learning topics.

However, a graph does not directly provide efficient
minimum-priority extraction.

Therefore, graphs support dependency analysis while
the Binary Min-Heap manages recovery priority ordering.

### Final Justification

The Binary Min-Heap was selected because it provides
efficient minimum extraction, priority insertion and
simple array-based storage.

These characteristics directly support the requirements
of academic task prioritization and recovery planning.

## 10. Supporting Algorithm — Breadth-First Search

Breadth-First Search (BFS) traverses prerequisite
relationships using an adjacency-list representation.

### Algorithm Procedure

1. Identify the starting topic.
2. Add the starting topic to a queue.
3. Visit directly dependent topics.
4. Mark newly discovered topics as visited.
5. Continue traversing downstream dependencies.
6. Return all unique affected topics.

A visited collection prevents duplicate counting and
repeated traversal.

### Time Complexity

O(V + E) for a single traversal.

V represents vertices.
E represents dependency edges.

### Space Complexity

O(V + E), including adjacency-list storage.

The full learning debt analysis may require multiple
traversals depending on the number of debt topics.

### Algorithm Justification

BFS was selected because it provides systematic,
iterative exploration of downstream dependencies.

Depth-First Search could also perform reachability
analysis with the same asymptotic complexity.

BFS provides a convenient level-oriented traversal
without requiring recursive function calls.

## 11. Weighted Recovery Priority Model

Recovery priority is calculated using four factors.

| Factor | Weight |
|---|---:|
| Deadline urgency | 35% |
| Academic importance | 25% |
| Dependency impact | 25% |
| Confidence deficit | 15% |

### Weighted Formula

S = 0.35U + 0.25I + 0.25D + 0.15C

Where:

- S = Weighted recovery score
- U = Deadline urgency
- I = Academic importance
- D = Dependency impact
- C = Confidence deficit

All factors are normalized between zero and one.

### Unknown Confidence

When confidence is unknown, the remaining weights
are normalized:

S = (0.35U + 0.25I + 0.25D) / 0.85

### Priority Key

Priority Key = round(1000 * (1 - S))

Lower priority keys represent higher recovery importance.

### Priority Categories

| Priority Key | Category |
|---|---|
| 0–249 | CRITICAL |
| 250–499 | HIGH |
| 500–749 | MEDIUM |
| 750–1000 | LOW |

The selected weights are project-defined design
parameters rather than empirically optimized values.

## 12. Prerequisite Eligibility

The system traverses prerequisite relationships in reverse
to identify incomplete prerequisite topics.

Recovery activities remain blocked when required
prerequisites have not been completed.

Priority ordering does not override prerequisite eligibility.

Graph cycle validation is also performed during recovery
management to identify invalid dependency structures.

## 13. Database Design

### Feature-Owned Tables

#### academic_tasks

Stores academic tasks, deadlines, priority levels,
estimated durations and task statuses.

#### recovery_plans

Stores generated recovery plans, student ownership,
plan titles, statuses and timestamps.

#### recovery_items

Stores recovery activities, topic information,
recommendations, priority keys, estimated durations
and completion records.

### Shared Database Tables

- students
- subjects
- topics
- topic_prerequisites
- topic_progress

The feature reuses shared academic information rather
than maintaining duplicate student and learning records.

## 14. REST API Endpoints

### Academic Tasks

| Method | Endpoint |
|---|---|
| GET | /api/v1/academic-tasks |
| GET | /api/v1/academic-tasks/{taskId} |
| POST | /api/v1/academic-tasks |
| PUT | /api/v1/academic-tasks/{taskId} |
| PATCH | /api/v1/academic-tasks/{taskId}/status |
| DELETE | /api/v1/academic-tasks/{taskId} |
| GET | /api/v1/academic-tasks/upcoming |
| GET | /api/v1/academic-tasks/overdue |
| GET | /api/v1/academic-tasks/prioritized |

### Learning Debt

| Method | Endpoint |
|---|---|
| GET | /api/v1/learning-debt |
| POST | /api/v1/learning-debt/analyze |
| GET | /api/v1/learning-debt/impact/{topicId} |

### Recovery Planner

| Method | Endpoint |
|---|---|
| POST | /api/v1/recovery-plans/generate |
| GET | /api/v1/recovery-plans |
| GET | /api/v1/recovery-plans/{planId} |
| POST | /api/v1/recovery-plans/{planId}/recalculate |
| PATCH | /api/v1/recovery-plans/{planId}/status |
| PATCH | /api/v1/recovery-items/{itemId}/status |

## 15. Frontend Implementation

The feature contains three main interfaces.

### Academic Tasks

frontend/pages/academic-tasks.html

Provides academic task statistics, task management,
deadline filtering and heap-based priority ordering.

### Learning Debt Detector

frontend/pages/debt-detector.html

Displays detected learning debt, confidence levels,
dependency impact, recovery recommendations and
weighted priority calculations.

### Recovery Planner

frontend/pages/recovery-planner.html

Provides recovery plan generation, plan management,
activity status management and prerequisite information.

### Supporting Frontend Files

- frontend/assets/css/debt-detector.css
- frontend/assets/js/debt-detector-api.js
- frontend/assets/js/academic-tasks.js
- frontend/assets/js/debt-detector.js
- frontend/assets/js/recovery-planner.js

All interfaces reuse the shared StudyRoute Master UI V3.0
design system, application shell and authentication.

## 16. Security Implementation

The feature incorporates:

- Session-based authentication.
- CSRF token protection.
- Parameterized SQL queries.
- Student-specific database operations.
- Server-side validation.
- Student ownership validation.
- Structured API error responses.
- Escaping of dynamic frontend content.
- Database transaction management.

Security acceptance requires successful verification
of student-specific read and write access restrictions.

## 17. Testing

The testing strategy includes:

- Data structure unit testing.
- Algorithm unit testing.
- Service testing using Mockito.
- Controller testing.
- REST API testing.
- Database persistence testing.
- Frontend integration testing.
- Authentication testing.
- Authorization testing.

Integration test results are maintained in:

docs/testing/debt-detector-integration-results.md

### Build Command

From the backend directory:

    .\mvnw.cmd clean install

### Run Command

    .\mvnw.cmd spring-boot:run

The application uses port 8080.

## 18. Current Limitations

- Final shared sidebar navigation requires team integration.
- Subject and topic ID inputs require named dropdowns.
- Recovery priority weights are fixed design parameters.
- Recovery durations are estimates.
- Concurrent recovery updates require final review.
- Full cross-feature system testing requires integration
  with the remaining team members' features.

## 19. Future Improvements

- Adaptive recovery priority weights.
- Personalized academic recommendations.
- Advanced dependency visualizations.
- Historical learning debt analytics.
- Calendar-based recovery scheduling.
- Adaptive study duration recommendations.

## 20. References

1. Cormen, T. H., Leiserson, C. E., Rivest, R. L.,
   and Stein, C. (2022).
   Introduction to Algorithms. Fourth Edition.
   MIT Press.

2. Sedgewick, R. and Wayne, K. (2011).
   Algorithms. Fourth Edition.
   Addison-Wesley.

3. Goodrich, M. T., Tamassia, R.,
   and Goldwasser, M. H. (2014).
   Data Structures and Algorithms in Java.
   Sixth Edition. Wiley.

4. StudyRoute Phase 2 Design Documentation.

5. StudyRoute Phase 3 Design Documentation.

6. StudyRoute Master Development Prompt V3.0.

7. Spring Boot Reference Documentation.
   https://docs.spring.io/spring-boot/

8. MariaDB Documentation.
   https://mariadb.com/docs/

## 21. Conclusion

The Learning Debt Detector and Recovery Planner demonstrates
the practical application of data structures and algorithms
within a full-stack software engineering project.

The custom Binary Min-Heap, Breadth-First Search,
weighted priority calculation and prerequisite eligibility
analysis work together to provide intelligent recovery
recommendations.

The feature combines academic task management, learning
debt detection, database persistence, REST API integration
and responsive frontend interfaces.

The implementation is prepared for team integration,
subject to final system and security verification.