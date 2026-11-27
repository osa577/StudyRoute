# StudyRoute — Algorithm Design and Pseudocode

> An Intelligent Study Planning and Learning Path Tool

## 1. Document Information

| Item                      | Details                                         |
| ------------------------- | ----------------------------------------------- |
| Project                   | StudyRoute                                      |
| Institution               | National Institute of Business Management       |
| Programme                 | Higher National Diploma in Software Engineering |
| Module                    | Programming, Data Structures and Algorithms     |
| Development Phase         | Phase 3 — Shared System Design                  |
| Document Version          | 1.0                                             |
| Document Status           | Draft for Team Review                           |
| Implementation Language   | Java                                            |
| Primary Data Structure    | Directed Graph                                  |
| Supporting Data Structure | Binary Min-Heap                                 |
| Graph Representation      | Adjacency List                                  |
| Primary Graph Algorithm   | Topological Sorting                             |

---

## 2. Introduction

This document defines the proposed data structures,
algorithms, pseudocode and computational processing
strategies for StudyRoute.

The algorithm architecture supports the three
innovative features specified in the approved
coursework proposal:

1. Prerequisite-Aware Learning Route Generator.
2. Learning Debt Detector and Recovery Planner.
3. What-If Study Route Simulator.

The algorithms will be implemented using Java and
integrated with the Spring Boot backend.

MariaDB will provide persistent academic information.

The core computational processing must be performed
using Java data structures and algorithms rather
than being replaced by database queries.

---

## 3. Algorithm Design Objectives

- Generate valid prerequisite-aware learning routes.
- Prevent circular learning dependencies.
- Identify currently eligible learning topics.
- Identify blocked learning topics.
- Detect incomplete foundational knowledge.
- Analyze the impact of learning debt.
- Prioritize academic tasks and recovery activities.
- Generate personalized study schedules.
- Respect academic deadlines and available study time.
- Evaluate hypothetical changes to study plans.
- Preserve original academic data during simulation.
- Maintain efficient algorithm implementations.
- Support independent algorithm testing.
- Maintain identifiable individual contributions.
- Support clear individual viva explanations.

---

## 4. Algorithm Responsibility Allocation

| Algorithm                              | Responsible Developer |
| -------------------------------------- | --------------------- |
| Directed Graph Implementation          | Methmal               |
| Adjacency List Implementation          | Methmal               |
| Graph Construction                     | Methmal               |
| Topological Sorting                    | Methmal               |
| Cycle Detection                        | Methmal               |
| Prerequisite Eligibility Analysis      | Methmal               |
| Learning Debt Detection                | Appu                  |
| Dependency Impact Analysis             | Appu                  |
| Breadth-First Search for Debt Analysis | Appu                  |
| Recovery Priority Calculation          | Appu                  |
| Custom Binary Min-Heap                 | Appu                  |
| Recovery Plan Generation               | Appu                  |
| Constraint-Based Scheduling            | Samarathunga          |
| Available Time Allocation              | Samarathunga          |
| Scenario State Management              | Samarathunga          |
| Alternative Schedule Generation        | Samarathunga          |
| Schedule Comparison                    | Samarathunga          |

All developers remain responsible for their complete
feature implementations, including frontend, backend,
database integration and testing.

---

## 5. Overall Algorithm Architecture

```mermaid
flowchart TD
    DB[(Academic Database)]
    DATA[Academic Domain Models]

    DB --> DATA

    DATA --> GRAPH[Directed Graph Construction]
    GRAPH --> CYCLE[Cycle Detection]

    CYCLE --> VALID{Valid Graph?}

    VALID -->|No| ERROR[Reject Invalid Dependencies]
    VALID -->|Yes| TOPO[Topological Sorting]

    TOPO --> ROUTE[Recommended Learning Path]
    GRAPH --> DEBT[Learning Debt Detection]

    DATA --> DEBT
    DEBT --> BFS[Dependency Impact Analysis]
    BFS --> PRIORITY[Priority Calculation]
    PRIORITY --> HEAP[Binary Min-Heap]
    HEAP --> RECOVERY[Recovery Plan]

    ROUTE --> SCHEDULER[Scheduling Engine]
    RECOVERY --> SCHEDULER
    DATA --> SCHEDULER

    SCHEDULER --> PLAN[Original Study Schedule]

    PLAN --> SCENARIO[Independent Scenario State]
    SCENARIO --> CHANGE[Apply Hypothetical Changes]
    CHANGE --> RECALC[Recalculate Schedule]
    RECALC --> COMPARE[Compare Schedules]

    ROUTE --> UI[StudyRoute Interface]
    RECOVERY --> UI
    PLAN --> UI
    COMPARE --> UI
```

---

# PART A — PREREQUISITE-AWARE LEARNING ROUTE GENERATOR

Responsible Developer: Methmal

Git Branch: feature/route-generator

---

## 6. Directed Graph Selection

### 6.1 Definition

A directed graph consists of vertices and directed edges.

In StudyRoute:

- A vertex represents a learning topic.
- A directed edge represents a prerequisite relationship.

A relationship from topic A to topic B indicates
that topic A must be learned before topic B.

### 6.2 Mathematical Representation

```text
G = (V, E)

V = Set of learning topics

E = Set of directed prerequisite relationships
```

### 6.3 Example

```mermaid
flowchart TD
    A[Java Fundamentals]
    B[Conditional Statements]
    C[Loops]
    D[Arrays]
    E[Data Structures]
    F[Graph Algorithms]

    A --> B
    A --> C
    B --> D
    C --> D
    D --> E
    E --> F
```

### 6.4 Justification

A directed graph is appropriate because:

- Learning dependencies have a specific direction.
- A topic may have multiple prerequisites.
- A topic may support multiple dependent topics.
- Cross-subject dependencies can be represented.
- Circular dependencies can be detected.
- Valid learning sequences can be generated.
- Affected learning topics can be identified.

A linear data structure alone cannot efficiently
represent these multiple dependency relationships.

---

## 7. Graph Representation — Adjacency List

### 7.1 Proposed Java Representation

```java
Map<Long, List<Long>> adjacencyList;

Map<Long, List<Long>> reverseAdjacencyList;

Map<Long, Integer> indegree;
```

The forward adjacency list stores dependent topics.

The reverse adjacency list stores prerequisite topics.

The indegree map stores the number of incoming
prerequisite edges for each vertex.

### 7.2 Example

```text
1 -> [2, 3]
2 -> [4]
3 -> [4]
4 -> [5]
5 -> [6]
6 -> []
```

### 7.3 Reverse Adjacency List

```text
1 -> []
2 -> [1]
3 -> [1]
4 -> [2, 3]
5 -> [4]
6 -> [5]
```

### 7.4 Indegree Representation

| Topic                  | Indegree |
| ---------------------- | -------- |
| Java Fundamentals      | 0        |
| Conditional Statements | 1        |
| Loops                  | 1        |
| Arrays                 | 2        |
| Data Structures        | 1        |
| Graph Algorithms       | 1        |

### 7.5 Space Complexity

Adjacency list:

```text
O(V + E)
```

Adjacency matrix:

```text
O(V²)
```

The adjacency list is preferred because academic
prerequisite graphs are expected to be relatively
sparse.

Maintaining forward and reverse adjacency lists
still requires O(V + E) asymptotic space.

---

## 8. Graph Construction Algorithm

### Inputs

- Student identifier.
- Learning topic collection.
- Topic prerequisite collection.

### Outputs

- Directed graph.
- Forward adjacency list.
- Reverse adjacency list.
- Indegree information.

### Pseudocode

```text
ALGORITHM BuildGraph(topics, prerequisites)

    CREATE empty adjacencyList
    CREATE empty reverseAdjacencyList
    CREATE empty indegreeMap

    FOR EACH topic IN topics

        adjacencyList[topic.id] = empty list
        reverseAdjacencyList[topic.id] = empty list
        indegreeMap[topic.id] = 0

    END FOR

    FOR EACH relationship IN prerequisites

        prerequisite = relationship.prerequisiteTopicId
        dependent = relationship.dependentTopicId

        IF either vertex does not exist
            RETURN invalid graph error
        END IF

        IF prerequisite = dependent
            RETURN invalid relationship error
        END IF

        IF edge already exists
            RETURN duplicate edge error
        END IF

        ADD dependent TO adjacencyList[prerequisite]

        ADD prerequisite TO
            reverseAdjacencyList[dependent]

        indegreeMap[dependent] =
            indegreeMap[dependent] + 1

    END FOR

    RETURN constructed graph

END ALGORITHM
```

A hash-based edge set may be used for expected
constant-time duplicate edge detection.

Isolated vertices must be included even when they
have no prerequisite relationships.

### Complexity

- Expected time complexity: O(V + E)
- Space complexity: O(V + E)

---

## 9. Circular Dependency Detection

A valid learning dependency graph must be a
Directed Acyclic Graph (DAG).

An invalid relationship occurs when a topic directly
or indirectly becomes its own prerequisite.

### Invalid Example

```mermaid
flowchart LR
    A[Topic A] --> B[Topic B]
    B --> C[Topic C]
    C --> A
```

### Proposed Detection Strategy

Use Kahn's algorithm to determine whether all
vertices can be processed.

If fewer vertices are processed than the total
number of graph vertices, a cycle exists.

An additional DFS-based traversal may be used to
identify the specific cycle path for error messages.

### Pseudocode

```text
ALGORITHM HasCycle(graph)

    result = TopologicalSort(graph)

    IF result.processedCount < graph.vertexCount
        RETURN true
    END IF

    RETURN false

END ALGORITHM
```

### Prerequisite Insertion Validation

```text
ALGORITHM AddPrerequisite(prerequisite, dependent)

    VALIDATE student ownership
    VALIDATE both topic identifiers

    IF prerequisite = dependent
        RETURN SELF_REFERENCE_ERROR
    END IF

    IF relationship already exists
        RETURN DUPLICATE_RESOURCE
    END IF

    CREATE candidate graph

    ADD proposed edge TO candidate graph

    IF HasCycle(candidate graph)
        RETURN CIRCULAR_DEPENDENCY
    END IF

    SAVE prerequisite relationship

    RETURN success

END ALGORITHM
```

Graph validation and database insertion must occur
within an appropriate transaction to prevent
concurrent requests from introducing a cycle.

### Complexity

- Time complexity: O(V + E)
- Auxiliary space complexity: O(V)

---

## 10. Kahn's Topological Sorting Algorithm

### Purpose

Generate a valid learning order in which every
prerequisite appears before its dependent topic.

### Supporting Data Structure

FIFO Queue.

### Inputs

- Directed graph.
- Indegree map.

### Outputs

- Ordered topic identifiers.
- Processed vertex count.
- Cycle validation result.

### Pseudocode

```text
ALGORITHM TopologicalSort(graph)

    CREATE empty queue
    CREATE empty result

    workingIndegree = COPY graph.indegree

    FOR EACH vertex IN graph.vertices

        IF workingIndegree[vertex] = 0
            ENQUEUE vertex
        END IF

    END FOR

    WHILE queue is not empty

        current = DEQUEUE queue

        ADD current TO result

        FOR EACH dependent IN graph.adjacencyList[current]

            workingIndegree[dependent] =
                workingIndegree[dependent] - 1

            IF workingIndegree[dependent] = 0
                ENQUEUE dependent
            END IF

        END FOR

    END WHILE

    IF SIZE(result) != graph.vertexCount
        RETURN invalid result with cycle indicator
    END IF

    RETURN valid result containing result

END ALGORITHM
```

The original indegree map must not be modified.

A stable input iteration order should be maintained
to provide reproducible results where possible.

If additional sorting is introduced to establish
that order, its computational cost must be included.

### Flowchart

```mermaid
flowchart TD
    A[Start] --> B[Copy Indegree Map]
    B --> C[Enqueue Zero Indegree Vertices]
    C --> D{Queue Empty?}

    D -->|No| E[Remove First Vertex]
    E --> F[Add Vertex to Learning Order]
    F --> G[Reduce Indegree of Dependents]
    G --> H[Enqueue Newly Eligible Vertices]
    H --> D

    D -->|Yes| I{All Vertices Processed?}

    I -->|Yes| J[Return Valid Learning Order]
    I -->|No| K[Return Cycle Error]

    J --> L[End]
    K --> L
```

### Example Output

```text
Java Fundamentals
Conditional Statements
Loops
Arrays
Data Structures
Graph Algorithms
```

Multiple valid topological orders may exist.

### Complexity

- Time complexity: O(V + E)
- Auxiliary space complexity: O(V)
- Total graph storage: O(V + E)

---

## 11. Progress-Aware Route Generation

The recommended learning route must consider
existing student progress.

### Proposed Rules

- Completed topics may be excluded from the
  displayed remaining learning sequence.
- Completed prerequisite topics remain part of the
  graph validation process.
- Incomplete prerequisites remain mandatory.
- Cross-subject prerequisite relationships must
  be considered.
- Isolated incomplete topics remain eligible.
- A completed topic is not automatically treated
  as having high confidence.
- Reopening a prerequisite does not erase historical
  completion records of its dependent topics.
- Unsatisfied foundational dependencies should
  be reported when recommending further learning.

### Pseudocode

```text
ALGORITHM GenerateLearningRoute(
    topics,
    prerequisites,
    progress,
    selectedSubjects,
    includeCompleted
)

    graph = BuildGraph(topics, prerequisites)

    result = TopologicalSort(graph)

    IF result is invalid
        RETURN CIRCULAR_DEPENDENCY
    END IF

    scope = topics in selected subjects

    IF no subjects selected
        scope = all topics
    END IF

    EXPAND scope to include required
        cross-subject prerequisite topics

    CREATE empty learningRoute

    FOR EACH topicId IN result.order

        IF topicId belongs to scope

            IF includeCompleted OR
               topic is not completed

                ADD topicId TO learningRoute

            END IF

        END IF

    END FOR

    eligibility =
        AnalyzeEligibility(graph, progress)

    RETURN learningRoute and scoped eligibility

END ALGORITHM
```

The topological learning order represents a
recommended future sequence.

It does not mean that all topics in the sequence
are immediately eligible.

---

## 12. Prerequisite Eligibility Analysis

A topic is currently eligible when it is incomplete
and all its mandatory prerequisite topics are
completed.

Transitive foundational dependencies must also
be considered when a prerequisite has been reopened.

### Efficient Proposed Approach

Process vertices in topological order.

Maintain a boolean value indicating whether each
topic's complete prerequisite chain is satisfied.

### Pseudocode

```text
ALGORITHM AnalyzeEligibility(graph, progress)

    order = TopologicalSort(graph)

    CREATE empty chainSatisfied map
    CREATE empty eligibleTopics
    CREATE empty blockedTopics

    FOR EACH topic IN order

        allSatisfied = true

        FOR EACH prerequisite IN
            graph.reverseAdjacencyList[topic]

            IF prerequisite is not completed OR
               chainSatisfied[prerequisite] = false

                allSatisfied = false

            END IF

        END FOR

        chainSatisfied[topic] = allSatisfied

        IF topic is not completed

            IF allSatisfied
                ADD topic TO eligibleTopics
            ELSE
                ADD topic TO blockedTopics
            END IF

        END IF

    END FOR

    RETURN eligibleTopics and blockedTopics

END ALGORITHM
```

Detailed missing prerequisite explanations can
be generated using reverse graph traversal.

### Complexity

- Basic eligibility classification: O(V + E)
- Detailed traversal for one topic: O(V + E)
- Detailed explanations for every blocked topic
  may require additional processing.

---

## 13. Proposed Route Generator Classes

```text
features/routegenerator/algorithm/
├── DirectedGraph.java
├── GraphBuilder.java
├── TopologicalSorter.java
├── CycleDetector.java
└── EligibilityAnalyzer.java
```

Supporting result classes:

```text
features/routegenerator/model/
├── RouteResult.java
├── GraphValidationResult.java
└── BlockedTopic.java
```

These class names are proposed.

The responsible developer will refine their
implementation and maintain algorithm test evidence.

---

# PART B — LEARNING DEBT DETECTOR AND RECOVERY PLANNER

Responsible Developer: Appu

Git Branch: feature/debt-detector

---

## 14. Learning Debt Definition

Learning debt refers to incomplete foundational
learning or insufficient self-assessed confidence
that may negatively affect future academic work.

StudyRoute identifies learning debt through:

- Topic completion status.
- Prerequisite relationships.
- Self-assessed confidence.
- Affected dependent topics.
- Upcoming academic deadlines.
- Academic task importance.

Learning debt is an application-generated academic
planning indicator, not a formal assessment of
student ability.

---

## 15. Learning Debt Detection Algorithm

### Proposed Detection Rules

A foundational topic may be identified as learning
debt when:

1. The topic is incomplete and has dependent topics.

OR

2. The topic has dependent topics and its recorded
   confidence is below the agreed threshold.

The initial proposed low-confidence threshold is 60.

Unknown confidence must not be interpreted as zero.

Incomplete isolated topics remain normal learning
activities unless additional agreed criteria apply.

### Pseudocode

```text
ALGORITHM DetectLearningDebt(graph, topics, progress)

    CREATE empty debtTopics

    FOR EACH topic IN topics

        isFoundational =
            graph.getDependents(topic.id) is not empty

        incomplete =
            topic completion status != COMPLETED

        lowConfidence =
            confidence is known AND confidence < 60

        IF isFoundational AND
           (incomplete OR lowConfidence)

            debt = CREATE DebtAssessment

            debt.topicId = topic.id

            IF incomplete
                ADD INCOMPLETE_FOUNDATION to reasons
            END IF

            IF lowConfidence
                ADD LOW_CONFIDENCE to reasons
            END IF

            debt.affectedTopics =
                AnalyzeDependencyImpact(graph, topic.id)

            ADD debt TO debtTopics

        END IF

    END FOR

    RETURN debtTopics

END ALGORITHM
```

Missing progress records represent NOT_STARTED.

Low confidence alone does not invalidate a topic's
completed status or automatically block its
dependent topics.

The final debt detection criteria must be reviewed
by the responsible developer.

---

## 16. Breadth-First Search — Dependency Impact Analysis

### Purpose

Identify all learning topics that directly or
indirectly depend on a selected foundational topic.

### Example

```mermaid
flowchart TD
    A[Java Fundamentals - Learning Debt]
    B[Conditional Statements]
    C[Loops]
    D[Arrays]
    E[Data Structures]

    A --> B
    A --> C
    B --> D
    C --> D
    D --> E
```

Affected topics:

- Conditional Statements
- Loops
- Arrays
- Data Structures

Affected topics must be counted only once,
even when multiple dependency paths exist.

### Supporting Data Structures

- FIFO Queue
- Visited Set
- Forward Adjacency List

### Pseudocode

```text
ALGORITHM AnalyzeDependencyImpact(graph, sourceTopic)

    CREATE empty queue
    CREATE empty visited set
    CREATE empty affectedTopics

    ADD sourceTopic TO visited
    ENQUEUE sourceTopic

    WHILE queue is not empty

        current = DEQUEUE queue

        FOR EACH dependent IN graph.getDependents(current)

            IF dependent NOT IN visited

                ADD dependent TO visited
                ADD dependent TO affectedTopics

                ENQUEUE dependent

            END IF

        END FOR

    END WHILE

    RETURN affectedTopics

END ALGORITHM
```

### Complexity

For one traversal:

- Time complexity: O(V + E)
- Auxiliary space complexity: O(V)

For D identified debt topics:

```text
Worst-case time complexity:

O(D × (V + E))
```

Repeated traversals may be optimized if required,
but their actual processing cost must be documented.

---

## 17. Recovery Priority Calculation

The recovery priority algorithm determines the
relative importance of identified learning debt.

### Proposed Priority Factors

| Factor              | Meaning                                       |
| ------------------- | --------------------------------------------- |
| Deadline Urgency    | How soon related academic work is due         |
| Academic Importance | User-defined task priority                    |
| Dependency Impact   | Number of affected learning topics            |
| Confidence Deficit  | Difference from full self-assessed confidence |

### Proposed Weighted Model

Each factor is normalized to a value between
zero and one.

```text
UrgencyScore =
    1 - MIN(MAX(daysUntilDeadline, 0), 14) / 14

ImportanceScore =
    (5 - taskPriorityLevel) / 4

ImpactScore =
    affectedTopicCount / MAX(totalTopics - 1, 1)

ConfidenceDeficit =
    (100 - confidenceLevel) / 100
```

Rules:

- Related tasks include tasks linked to the debt
  topic or its affected dependent topics.
- Completed and cancelled tasks are excluded.
- Use the earliest applicable deadline.
- Use the highest applicable task importance.
- If no deadline exists, urgency is zero.
- If no related task exists, importance uses
  the proposed neutral value of 0.5.
- Unknown confidence is excluded from the
  weighted calculation.
- Remaining weights are normalized when
  confidence is unavailable.

### Proposed Weighted Priority Score

```text
WeightedScore =
      (UrgencyScore × 0.35)
    + (ImportanceScore × 0.25)
    + (ImpactScore × 0.25)
    + (ConfidenceDeficit × 0.15)
```

When confidence is unknown, divide the sum of
the first three weighted components by 0.85.

### Min-Heap Priority Key

```text
PriorityKey =
    ROUND(1000 × (1 - WeightedScore))
```

A smaller priority key represents a higher priority.

The resulting key is between 0 and 1000.

### Priority Key Interpretation

| Key Range | Proposed Category |
| --------- | ----------------- |
| 0–249     | Critical          |
| 250–499   | High              |
| 500–749   | Medium            |
| 750–1000  | Low               |

### Equal Priority Handling

When two activities have the same priority key:

1. Prefer the activity with the earlier deadline.
2. Treat activities without deadlines as later.
3. Prefer the lower stable activity identifier.

This produces deterministic processing order.

The weight values, deadline horizon, confidence
threshold and category boundaries are proposed
design choices.

They are not scientifically validated measures.

Appu must review, refine and justify the final
priority calculation during individual development.

---

## 18. Binary Min-Heap

### Definition

A binary min-heap is a complete binary tree
in which each parent has a priority value less
than or equal to its children.

StudyRoute will implement the heap using an
array-based representation.

### Example

```mermaid
flowchart TD
    A["5 - Java Fundamentals"]
    B["10 - Loops"]
    C["15 - Conditionals"]
    D["20 - Arrays"]
    E["25 - Data Structures"]

    A --> B
    A --> C
    B --> D
    B --> E
```

### Array Representation

```text
[5, 10, 15, 20, 25]
```

### Index Calculations

For a zero-indexed array:

```text
Parent Index = FLOOR((i - 1) / 2)

Left Child Index = (2 × i) + 1

Right Child Index = (2 × i) + 2
```

The parent formula applies only when i > 0.

### Proposed Java Interface

```java
public interface MinPriorityQueue<T> {

    void insert(T item);

    T extractMin();

    T peek();

    int size();

    boolean isEmpty();
}
```

The custom implementation must not delegate its
core operations to Java's built-in PriorityQueue.

ArrayList may be used as the underlying storage.

The ordering mechanism must support a comparator
or equivalent deterministic priority comparison.

For the initial contract, peek and extractMin
throw NoSuchElementException when the heap is empty.

Null heap elements are prohibited.

---

## 19. Heap Insertion Algorithm

### Pseudocode

```text
ALGORITHM Insert(item)

    ADD item TO end of heap

    index = heap.size - 1

    WHILE index > 0

        parent = FLOOR((index - 1) / 2)

        IF heap[index] has higher priority
           than heap[parent]

            SWAP heap[index] and heap[parent]

            index = parent

        ELSE

            BREAK

        END IF

    END WHILE

END ALGORITHM
```

### Complexity

- Time complexity: O(log n)
- Auxiliary space complexity: O(1)

Dynamic backing-array resizing may occasionally
require additional copying.

---

## 20. Heap Minimum Extraction Algorithm

### Pseudocode

```text
ALGORITHM ExtractMin()

    IF heap is empty
        THROW NoSuchElementException
    END IF

    minimum = heap[0]

    REPLACE heap[0] with last element

    REMOVE last element

    index = 0

    WHILE index has a left child

        left = 2 * index + 1
        right = 2 * index + 2

        smallest = left

        IF right exists AND
           heap[right] has higher priority
           than heap[left]

            smallest = right

        END IF

        IF heap[smallest] has higher priority
           than heap[index]

            SWAP heap[smallest] and heap[index]

            index = smallest

        ELSE

            BREAK

        END IF

    END WHILE

    RETURN minimum

END ALGORITHM
```

### Complexity

- Time complexity: O(log n)
- Auxiliary space complexity: O(1)

---

## 21. Heap Operation Complexity

| Operation                   | Complexity |
| --------------------------- | ---------- |
| Minimum element lookup      | O(1)       |
| Element insertion           | O(log n)   |
| Minimum extraction          | O(log n)   |
| Empty check                 | O(1)       |
| Size retrieval              | O(1)       |
| Bottom-up heap construction | O(n)       |
| Heap storage                | O(n)       |

Building a heap through n individual insertions
requires O(n log n) worst-case time.

Bottom-up heap construction requires O(n).

---

## 22. Recovery Plan Generation

### Inputs

- Identified learning debt.
- Topic prerequisite graph.
- Academic tasks and deadlines.
- Student confidence information.
- Estimated recovery durations.

### Outputs

- Recovery activities.
- Calculated priority keys.
- Recovery explanations.
- Estimated recovery duration.
- Prerequisite eligibility information.

### Pseudocode

```text
ALGORITHM GenerateRecoveryPlan(academicData)

    graph = BuildGraph(
        academicData.topics,
        academicData.prerequisites
    )

    debtTopics = DetectLearningDebt(
        graph,
        academicData.topics,
        academicData.progress
    )

    CREATE empty custom minHeap

    FOR EACH debt IN debtTopics

        priorityKey = CalculatePriority(debt)

        activity = CreateRecoveryActivity(
            debt,
            priorityKey
        )

        ADD activity TO minHeap

    END FOR

    CREATE empty prioritizedActivities

    WHILE minHeap is not empty

        activity = ExtractMin()

        ADD activity TO prioritizedActivities

    END WHILE

    CLASSIFY activities as currently
        eligible or blocked

    RETURN recovery plan containing
        prioritizedActivities and eligibility

END ALGORITHM
```

Priority ranking does not override prerequisite
requirements.

The scheduling engine must select only activities
that are eligible at the planned point in time.

Blocked recovery items remain visible in the
recovery plan with meaningful explanations.

---

## 23. Proposed Debt Detector Classes

```text
features/debtdetector/algorithm/
├── BinaryMinHeap.java
├── LearningDebtAnalyzer.java
├── DependencyImpactAnalyzer.java
├── PriorityCalculator.java
└── RecoveryPlanGenerator.java
```

Supporting result classes:

```text
features/debtdetector/model/
├── DebtAssessment.java
├── DependencyImpact.java
├── PrioritizedActivity.java
└── RecoveryResult.java
```

The responsible developer must implement the
heap operations and learning debt logic.

Shared graph representations may be reused
through the agreed graph interface.

---

# PART C — WHAT-IF STUDY ROUTE SIMULATOR

Responsible Developer: Samarathunga

Git Branch: feature/what-if-simulator

---

## 24. Scheduling Algorithm Selection

The proposed scheduling approach combines:

- Directed graph dependency constraints.
- Priority-based activity selection.
- Custom binary min-heap operations.
- Available time interval processing.
- Greedy scheduling decisions.
- Scenario-based recalculation.

The initial implementation uses a heuristic
scheduling strategy rather than an exhaustive
optimization algorithm.

It must produce valid schedules and report
activities that cannot be accommodated.

It does not guarantee a globally optimal schedule.

---

## 25. Scheduling Inputs and Outputs

### Inputs

- Learning topics.
- Topic prerequisite relationships.
- Current learning progress.
- Academic tasks.
- Academic deadlines.
- Academic task priorities.
- Recovery activities.
- Estimated remaining study durations.
- Available study periods.
- Preferred study periods.
- Schedule start and end dates.
- Existing completed study sessions.

### Outputs

- Daily or weekly study schedule.
- Allocated academic activities.
- Study session starting and ending times.
- Unscheduled activities.
- Scheduling conflict explanations.
- Deadline risk warnings.
- Total scheduled study minutes.

---

## 26. Scheduling Constraints

### Hard Constraints

A generated planned session must:

- Belong to the authorized student.
- Occur within the requested date range.
- Occur within an available study interval.
- Have a positive duration.
- Avoid overlapping other planned sessions.
- Respect mandatory prerequisite relationships.
- Avoid modifying completed historical sessions.
- Finish before an applicable task deadline.
- Reference exactly one academic activity.

### Soft Constraints

The algorithm should:

- Prioritize urgent academic activities.
- Prioritize academically important tasks.
- Prefer designated preferred study periods.
- Minimize unnecessary schedule gaps.
- Reduce unnecessary session fragmentation.
- Prioritize foundational learning where required.

When an activity cannot satisfy hard constraints,
it must remain unscheduled with an explanation.

---

## 27. Scheduling Activity Model

The scheduling engine will process a common
activity representation.

Proposed fields:

```text
Activity Identifier
Activity Type
Related Topic Identifier
Estimated Remaining Minutes
Applicable Deadline
Priority Key
Required Prerequisite Topic Identifiers
```

Activity types:

- TOPIC
- ACADEMIC_TASK
- RECOVERY_ITEM

The activity identity must combine its type
and identifier.

This prevents collisions between identical numeric
identifiers originating from different tables.

---

## 28. Study Duration and Session Splitting

The initial proposed design supports splitting
long activities across multiple available intervals.

Remaining study duration is calculated from the
estimated duration and applicable completed work.

```text
RemainingMinutes =
    MAX(0, EstimatedMinutes - CompletedMinutes)
```

Completed minutes must not be counted multiple
times when historical schedules are copied.

Topic, task and recovery workloads are separate
unless the team explicitly defines a valid
relationship that permits shared credit.

Finishing a revision activity does not automatically
establish mastery of the related topic.

The scheduling engine may forecast that an
incomplete prerequisite will be finished after
its full remaining workload has been scheduled.

This forecast permits planning of future dependent
activities, but must not update actual topic
completion status.

---

## 29. Study Schedule Generation Algorithm

### Pseudocode

```text
ALGORITHM GenerateSchedule(input)

    VALIDATE scheduling inputs

    graph = BuildGraph(
        input.topics,
        input.prerequisites
    )

    IF graph contains cycle
        RETURN invalid schedule result
    END IF

    activities = BuildRemainingActivities(input)

    availability = NormalizeAvailability(
        input.availablePeriods
    )

    REMOVE unavailable or elapsed portions
        from future scheduling intervals

    SORT availability chronologically

    INITIALIZE projected completion state
        from actual topic progress

    CREATE empty scheduledSessions
    CREATE empty warnings
    CREATE empty unscheduledActivities

    FOR EACH interval IN availability

        currentTime = interval.start

        WHILE currentTime < interval.end

            eligibleActivities = FIND activities
                with remaining work and satisfied
                projected prerequisite constraints

            eligibleActivities = FILTER activities
                that can use the remaining interval

            IF eligibleActivities is empty
                BREAK
            END IF

            CREATE empty custom minHeap

            FOR EACH activity IN eligibleActivities

                CALCULATE current priority

                INSERT activity INTO minHeap

            END FOR

            selectedActivity = ExtractMin()

            availableMinutes =
                interval.end - currentTime

            duration = MIN(
                selectedActivity.remainingMinutes,
                availableMinutes,
                time remaining before deadline
            )

            IF duration <= 0
                EXCLUDE selected activity for
                    this interval
                CONTINUE with remaining candidates
            END IF

            session = CREATE StudySession(
                selectedActivity,
                currentTime,
                currentTime + duration
            )

            ADD session TO scheduledSessions

            selectedActivity.remainingMinutes =
                selectedActivity.remainingMinutes
                - duration

            currentTime = currentTime + duration

            IF selectedActivity is a TOPIC AND
               selectedActivity.remainingMinutes = 0

                MARK topic as projected complete

            END IF

        END WHILE

    END FOR

    FOR EACH activity WITH remainingMinutes > 0

        ADD activity TO unscheduledActivities

        GENERATE reason for unscheduled work

    END FOR

    VALIDATE generated schedule

    RETURN sessions, unscheduledActivities,
        and warnings

END ALGORITHM
```

The deadline limit is omitted for activities
without an applicable deadline.

A prerequisite can only be projected as complete
after its required remaining learning time has
been allocated before the dependent activity.

Preferred periods may influence candidate selection
or interval reservation, but must not violate
chronological prerequisite constraints.

The initial chronological algorithm provides
a baseline. More effective use of preferred
periods is a proposed individual improvement.

---

## 30. Scheduling Complexity

Let:

```text
V = Number of topic vertices
E = Number of prerequisite edges
A = Number of academic activities
W = Number of available intervals
S = Number of generated sessions
K = Number of candidate-selection iterations
```

Graph construction:

```text
O(V + E)
```

Availability sorting:

```text
O(W log W)
```

A baseline scheduler that scans all activities
and rebuilds its heap for every selection may
require:

```text
O(K × A log A)
```

This selection bound assumes constant-time
eligibility and priority lookups after preprocessing.

Any repeated graph traversal, deadline processing
or additional validation must be included separately.

The final complexity must be derived from the
actual implemented algorithm.

Maintaining reusable eligible-activity heaps
and updated dependency counters may improve
the baseline implementation.

---

## 31. What-If Scenario Types

| Scenario               | Description                                      |
| ---------------------- | ------------------------------------------------ |
| MISSED_SESSION         | One or more planned sessions cannot be completed |
| REDUCED_AVAILABILITY   | Available study time is reduced                  |
| INCREASED_AVAILABILITY | Additional study time becomes available          |
| DEADLINE_CHANGE        | An academic deadline changes                     |
| COMBINED               | Multiple hypothetical changes occur              |

All hypothetical changes must be isolated from
the actual academic records until explicitly accepted.

---

## 32. Independent Scenario State

The simulator must create an independent
representation of the original academic data.

### Proposed Scenario State

```text
ScenarioState
├── Base Schedule Identifier
├── Base Schedule Version
├── Original Academic Activities
├── Copied Academic Activities
├── Original Availability
├── Modified Availability
├── Original Study Sessions
├── Simulated Study Sessions
└── Hypothetical Changes
```

Mutable collections must be copied independently.

Immutable Java records may be safely reused when
they cannot be modified.

The simulation algorithm must not directly
update persistent academic records.

Simulation metadata and proposed sessions may
be stored in their dedicated simulation tables.

---

## 33. What-If Simulation Algorithm

### Pseudocode

```text
ALGORITHM SimulateScenario(baseSchedule, changes)

    VALIDATE base schedule ownership
    VALIDATE scenario inputs

    originalState = LoadAcademicState(baseSchedule)

    scenarioState = CreateIndependentCopy(
        originalState
    )

    FOR EACH hypotheticalChange IN changes

        APPLY hypotheticalChange TO scenarioState

    END FOR

    PRESERVE completed historical sessions

    IF scenario contains missed sessions

        EXCLUDE missed time slots from scheduling
            where the scenario requires it

        RETURN unfinished workload to
            remaining academic activities

    END IF

    IF scenario contains availability changes

        REPLACE affected availability periods
            in scenarioState

    END IF

    IF scenario contains deadline changes

        UPDATE copied academic task deadlines

    END IF

    simulatedSchedule = GenerateSchedule(
        scenarioState
    )

    comparison = CompareSchedules(
        originalState.schedule,
        simulatedSchedule
    )

    STORE simulation results separately

    RETURN simulatedSchedule and comparison

END ALGORITHM
```

Completed and historical sessions are not treated
as new future activities.

Missed sessions do not receive completion credit.

The actual original schedule remains unchanged.

---

## 34. Schedule Comparison Algorithm

### Comparison Factors

- Number of original study sessions.
- Number of simulated study sessions.
- Total scheduled study minutes.
- Rescheduled sessions.
- Newly added sessions.
- Removed sessions.
- Unscheduled activities.
- Remaining study workload.
- Deadline conflicts and risks.
- Availability utilization.

### Pseudocode

```text
ALGORITHM CompareSchedules(original, simulated)

    CREATE empty comparisonResult

    CALCULATE original scheduled minutes
    CALCULATE simulated scheduled minutes

    MATCH sessions using source session references
        and stable academic activity identities

    IDENTIFY unchanged sessions
    IDENTIFY rescheduled sessions
    IDENTIFY added sessions
    IDENTIFY removed sessions

    HANDLE one-to-many matches when
        original sessions are split

    COMPARE remaining academic workloads

    COMPARE deadline risks

    CALCULATE available time utilization

    GENERATE explanations and warnings

    RETURN comparisonResult

END ALGORITHM
```

When a session is split into multiple sessions,
the comparison must avoid counting its workload
multiple times.

A reference from a simulated session to its
original session may be retained when applicable.

---

## 35. Simulation Acceptance Algorithm

### Purpose

Safely apply a simulated schedule only after
the student explicitly accepts it.

### Pseudocode

```text
ALGORITHM AcceptSimulation(scenarioId, expectedVersion)

    BEGIN TRANSACTION

    ACQUIRE appropriate student-level lock

    RETRIEVE simulation scenario

    VALIDATE student ownership

    IF scenario.status != GENERATED

        ROLLBACK
        RETURN INVALID_STATE_TRANSITION

    END IF

    RETRIEVE original schedule

    IF original version != expectedVersion OR
       original version != scenario.baseScheduleVersion

        ROLLBACK
        RETURN STALE_SIMULATION

    END IF

    VALIDATE current academic information

    VALIDATE current prerequisites

    VALIDATE current academic deadlines

    VALIDATE current availability

    VALIDATE projected schedule constraints

    IF required information has changed
        and invalidates the scenario

        ROLLBACK
        RETURN STALE_SIMULATION

    END IF

    REQUIRE explicit confirmation for
        hypothetical academic data changes

    CREATE revised study schedule

    PRESERVE relevant historical session information

    SAVE accepted future study sessions

    APPLY approved deadline and availability changes

    ARCHIVE previous active schedule

    ACTIVATE revised schedule

    UPDATE scenario status to ACCEPTED

    RECORD accepted schedule identifier

    COMMIT

    RETURN accepted schedule

END ALGORITHM
```

The schedule version alone cannot detect changes
to all associated academic information.

Current topic progress, prerequisite relationships,
tasks and availability must also be checked.

If any operation fails, all changes must be
rolled back.

---

## 36. Simulation Flowchart

```mermaid
flowchart TD
    A[Select Original Schedule]
    A --> B[Configure What-If Scenario]
    B --> C[Create Independent Scenario State]
    C --> D[Apply Hypothetical Changes]
    D --> E[Recalculate Study Schedule]
    E --> F[Validate Constraints]
    F --> G[Compare Original and Simulated Plans]
    G --> H[Display Results and Warnings]

    H --> I{Accept Scenario?}

    I -->|No| J[Discard Scenario]
    J --> K[Original Data Remains Unchanged]

    I -->|Yes| L[Revalidate Current Academic State]

    L --> M{Scenario Still Valid?}

    M -->|No| N[Request Scenario Regeneration]

    M -->|Yes| O[Begin Database Transaction]
    O --> P[Create Revised Schedule]
    P --> Q[Apply Approved Changes]
    Q --> R[Commit Transaction]
    R --> S[Activate Revised Schedule]
```

In the actual implementation, activation must
be performed inside the database transaction
before committing it.

---

## 37. Proposed Simulator Classes

```text
features/whatifsimulator/algorithm/
├── SchedulingEngine.java
├── AvailabilityProcessor.java
├── ActivitySelector.java
├── ScenarioProcessor.java
├── ScheduleComparator.java
└── ScheduleValidator.java
```

Supporting models:

```text
features/whatifsimulator/model/
├── SchedulingInput.java
├── SchedulingActivity.java
├── ScheduleResult.java
├── ScenarioState.java
├── ScenarioChanges.java
├── ScenarioComparison.java
└── UnscheduledActivity.java
```

The responsible developer must implement the
scheduling, recalculation and comparison logic.

Shared graph and min-heap operations may be
reused through agreed interfaces.

---

# PART D — SHARED ALGORITHM INTEGRATION

---

## 38. Shared Algorithm Interfaces

### 38.1 GraphOperations

Responsible Developer: Methmal

```java
public interface GraphOperations {

    List<Long> getPrerequisites(long topicId);

    List<Long> getDependents(long topicId);

    Set<Long> getAllPrerequisites(long topicId);

    Set<Long> getAffectedTopics(long topicId);

    boolean hasCycle();

    List<Long> topologicalOrder();
}
```

### 38.2 MinPriorityQueue

Responsible Developer: Appu

```java
public interface MinPriorityQueue<T> {

    void insert(T item);

    T extractMin();

    T peek();

    int size();

    boolean isEmpty();
}
```

### 38.3 SchedulingOperations

Responsible Developer: Samarathunga

```java
public interface SchedulingOperations {

    ScheduleResult generateSchedule(
        SchedulingInput input
    );
}
```

### Integration Rules

- Algorithms must receive validated Java models.
- Algorithm classes must not directly access MariaDB.
- Algorithm classes must not directly access HTTP.
- Shared interfaces must remain stable after approval.
- Changes to shared interfaces require coordination.
- Feature-specific processing remains with its owner.
- Algorithm state must be isolated per student
  and processing request.

---

## 39. Shared Processing Standards

### 39.1 Priority Ordering

Smaller calculated priority keys represent
higher processing priority.

All modules must apply consistent comparison rules.

### 39.2 Time Representation

Estimated durations are whole minutes.

Absolute timestamps use UTC.

Availability boundaries use integer minutes
from the start of a student-local calendar day.

### 39.3 Completion Representation

Actual learning completion must be distinguished
from projected schedule completion.

Simulation must not falsely update actual mastery
or completion records.

### 39.4 Invalid Graph Handling

If the prerequisite graph contains a cycle:

- Learning route generation must stop.
- Recovery planning that relies on valid learning
  order must stop.
- Prerequisite-aware scheduling must stop.
- A meaningful validation error must be returned.

### 39.5 Empty Data Handling

Empty academic datasets must produce valid
empty results rather than application failures.

Examples:

- No topics produces an empty learning route.
- No debt produces an empty recovery plan.
- No availability produces an unscheduled activity list.
- No pending activities produces an empty future schedule.

---

## 40. Integrated Example

### Learning Topics

| ID  | Topic                  | Duration | Status      | Confidence |
| --- | ---------------------- | -------- | ----------- | ---------- |
| 1   | Java Fundamentals      | 60 min   | IN_PROGRESS | 35         |
| 2   | Conditional Statements | 45 min   | NOT_STARTED | Unknown    |
| 3   | Loops                  | 45 min   | NOT_STARTED | Unknown    |
| 4   | Arrays                 | 90 min   | NOT_STARTED | Unknown    |
| 5   | Data Structures        | 120 min  | NOT_STARTED | Unknown    |

### Prerequisite Relationships

```text
1 -> 2
1 -> 3
2 -> 4
3 -> 4
4 -> 5
```

### Route Generator Output

```text
Recommended order:

Java Fundamentals
Conditional Statements
Loops
Arrays
Data Structures
```

Only Java Fundamentals is immediately eligible.

### Learning Debt Output

Java Fundamentals is identified as an incomplete
foundational topic with low confidence.

Conditional Statements, Loops and Arrays also
qualify as incomplete foundational topics under
the proposed detection rules.

### Example Study Availability

| Day       | Available Duration |
| --------- | ------------------ |
| Monday    | 120 minutes        |
| Tuesday   | 120 minutes        |
| Wednesday | 120 minutes        |
| Thursday  | 120 minutes        |

### Example Original Schedule

Assuming the full topic durations remain and
recovery activities are not selected separately:

| Day       | Activity               | Duration |
| --------- | ---------------------- | -------- |
| Monday    | Java Fundamentals      | 60 min   |
| Monday    | Conditional Statements | 45 min   |
| Monday    | Loops - Part 1         | 15 min   |
| Tuesday   | Loops - Part 2         | 30 min   |
| Tuesday   | Arrays                 | 90 min   |
| Wednesday | Data Structures        | 120 min  |

### Example What-If Scenario

All Monday study availability is removed.

### Example Simulated Schedule

| Day       | Activity               | Duration |
| --------- | ---------------------- | -------- |
| Tuesday   | Java Fundamentals      | 60 min   |
| Tuesday   | Conditional Statements | 45 min   |
| Tuesday   | Loops - Part 1         | 15 min   |
| Wednesday | Loops - Part 2         | 30 min   |
| Wednesday | Arrays                 | 90 min   |
| Thursday  | Data Structures        | 120 min  |

### Comparison

| Metric                   | Original  | Simulated |
| ------------------------ | --------- | --------- |
| Scheduled minutes        | 360       | 360       |
| Unscheduled minutes      | 0         | 0         |
| Prerequisite violations  | 0         | 0         |
| Final planned completion | Wednesday | Thursday  |

This example assumes no conflicting academic
deadlines and sufficient Thursday availability.

It demonstrates a feasible learning sequence,
dependency-aware scheduling and what-if recalculation.

---

## 41. Algorithm Complexity Summary

| Algorithm                   | Time Complexity                                    | Space Complexity         |
| --------------------------- | -------------------------------------------------- | ------------------------ |
| Graph Construction          | O(V + E), expected                                 | O(V + E)                 |
| Adjacency List Storage      | Not applicable                                     | O(V + E)                 |
| Kahn Topological Sorting    | O(V + E)                                           | O(V) auxiliary           |
| Cycle Detection             | O(V + E)                                           | O(V) auxiliary           |
| Single BFS Traversal        | O(V + E)                                           | O(V) auxiliary           |
| Basic Eligibility Analysis  | O(V + E)                                           | O(V) auxiliary           |
| Heap Insertion              | O(log n)                                           | O(1) auxiliary           |
| Heap Extraction             | O(log n)                                           | O(1) auxiliary           |
| Heap Minimum Lookup         | O(1)                                               | O(1)                     |
| Bottom-Up Heap Construction | O(n)                                               | O(n) total storage       |
| Availability Sorting        | O(W log W)                                         | Implementation dependent |
| Complete Debt Analysis      | Depends on debt count and related tasks            | Implementation dependent |
| Complete Scheduling         | Depends on final scheduling strategy               | Implementation dependent |
| Scenario Simulation         | State copying plus scheduling and comparison costs | Implementation dependent |

Final complexity analysis must reflect the
actual implemented code.

---

## 42. Algorithm Testing Strategy

### Graph and Route Generator Tests

| Test ID | Scenario                      | Expected Result               |
| ------- | ----------------------------- | ----------------------------- |
| ALG-G01 | Empty graph                   | Empty valid route             |
| ALG-G02 | Single topic                  | Topic returned                |
| ALG-G03 | Linear prerequisite chain     | Correct order                 |
| ALG-G04 | Branching dependency graph    | Valid topological order       |
| ALG-G05 | Multiple prerequisite parents | All parents precede dependent |
| ALG-G06 | Circular dependency           | Cycle detected                |
| ALG-G07 | Self-referencing edge         | Rejected                      |
| ALG-G08 | Duplicate edge                | Rejected                      |
| ALG-G09 | Isolated topic                | Included in route             |
| ALG-G10 | Completed prerequisite        | Dependent becomes eligible    |
| ALG-G11 | Incomplete prerequisite       | Dependent remains blocked     |
| ALG-G12 | Cross-subject prerequisite    | Dependency preserved          |
| ALG-G13 | Reopened foundational topic   | Unsatisfied chain identified  |

### Debt Detector and Heap Tests

| Test ID | Scenario                                      | Expected Result              |
| ------- | --------------------------------------------- | ---------------------------- |
| ALG-D01 | All foundations complete with high confidence | No learning debt             |
| ALG-D02 | Incomplete foundational topic                 | Debt identified              |
| ALG-D03 | Low recorded confidence                       | Debt identified              |
| ALG-D04 | Unknown confidence                            | Not interpreted as zero      |
| ALG-D05 | Multiple dependency paths                     | Affected topics counted once |
| ALG-D06 | Insert into empty heap                        | Root initialized             |
| ALG-D07 | Insert higher-priority activity               | Heap property maintained     |
| ALG-D08 | Extract minimum repeatedly                    | Correct priority order       |
| ALG-D09 | Equal priority values                         | Deterministic ordering       |
| ALG-D10 | Extract from empty heap                       | Documented exception         |
| ALG-D11 | Overdue related academic task                 | Urgency increased            |
| ALG-D12 | Blocked recovery activity                     | Not immediately scheduled    |

### Simulator and Scheduling Tests

| Test ID | Scenario                        | Expected Result                      |
| ------- | ------------------------------- | ------------------------------------ |
| ALG-S01 | Sufficient availability         | Activities scheduled                 |
| ALG-S02 | Insufficient availability       | Unscheduled work reported            |
| ALG-S03 | No availability                 | All pending work remains unscheduled |
| ALG-S04 | Overlapping availability inputs | Rejected or safely normalized        |
| ALG-S05 | Unfinished prerequisite         | Dependent activity delayed           |
| ALG-S06 | Activity longer than interval   | Activity split correctly             |
| ALG-S07 | Missed study session            | Remaining work recalculated          |
| ALG-S08 | Reduced availability            | Schedule adjusted                    |
| ALG-S09 | Increased availability          | Additional time considered           |
| ALG-S10 | Earlier deadline                | Priority and schedule recalculated   |
| ALG-S11 | Impossible deadline             | Risk or unscheduled work reported    |
| ALG-S12 | Combined scenario               | All changes considered               |
| ALG-S13 | Discard simulation              | Original data unchanged              |
| ALG-S14 | Accept stale simulation         | Acceptance rejected                  |
| ALG-S15 | Accept valid simulation         | Revised schedule created             |
| ALG-S16 | Failed acceptance               | Transaction rolled back              |
| ALG-S17 | Completed historical session    | Completion credit not duplicated     |
| ALG-S18 | Split-session comparison        | Workload counted correctly           |

---

## 43. Proposed Performance Evaluation

Algorithms should be evaluated using controlled
academic datasets.

| Dataset | Topics | Prerequisite Edges | Tasks |
| ------- | ------ | ------------------ | ----- |
| Small   | 10     | 15                 | 10    |
| Medium  | 100    | 200                | 50    |
| Large   | 1000   | 2500               | 500   |

Test dependency graphs must be valid DAGs unless
specifically testing circular dependency handling.

The proposed dataset sizes may be adjusted to
match the final application scope.

### Evaluation Metrics

- Execution time.
- Memory usage where measurable.
- Number of processed vertices.
- Number of processed edges.
- Heap insertion count.
- Heap extraction count.
- Number of generated sessions.
- Number of unscheduled activities.
- Scheduling constraint violations.

Java System.nanoTime may be used for basic
elapsed-time measurements.

Performance measurements should include warm-up
runs and repeated executions.

Database retrieval time and algorithm execution
time should be measured separately where possible.

No performance result should be claimed until
actual measurements have been collected.

---

## 44. Individual Development Evidence

Each developer must maintain evidence of their
own algorithm development.

Recommended evidence:

- Algorithm design notes.
- Individual pseudocode.
- Flowcharts.
- Java source code.
- Git commit history.
- Unit test implementations.
- Successful test results.
- Edge-case testing results.
- Debugging screenshots.
- Complexity analysis.
- Performance measurements.
- Explanations of technical challenges.
- Individual design improvements.

The common design document establishes the
integration foundation.

Each developer must independently refine,
implement, test and explain their assigned algorithms.

---

## 45. Requirements Traceability

| Algorithm Component               | Supported Requirements |
| --------------------------------- | ---------------------- |
| Graph Construction                | FR-028 to FR-029       |
| Cycle Detection                   | FR-030 to FR-031       |
| Topological Sorting               | FR-032 to FR-033       |
| Eligibility Analysis              | FR-034 to FR-037       |
| Learning Debt Detection           | FR-038 to FR-039       |
| Dependency Impact Analysis        | FR-040                 |
| Priority Calculation              | FR-041                 |
| Binary Min-Heap                   | FR-042 to FR-043       |
| Recovery Plan Generation          | FR-044 to FR-047       |
| Scheduling Algorithm              | FR-025 to FR-027       |
| Scenario Recalculation            | FR-048 to FR-054       |
| Schedule Comparison               | FR-055 to FR-056       |
| Simulation Acceptance and Discard | FR-057 to FR-058       |

Detailed traceability should be verified against
the shared functional requirements document.

---

## 46. Algorithm Design Verification Checklist

- [ ] Directed graph representation reviewed.
- [ ] Adjacency list implementation strategy approved.
- [ ] Edge direction confirmed.
- [ ] Topological sorting pseudocode reviewed.
- [ ] Cycle detection strategy approved.
- [ ] Prerequisite eligibility rules approved.
- [ ] Learning debt detection criteria reviewed.
- [ ] Confidence threshold reviewed.
- [ ] Dependency impact analysis reviewed.
- [ ] Priority formula reviewed.
- [ ] Priority tie-breaking rules approved.
- [ ] Binary min-heap design reviewed.
- [ ] Scheduling constraints approved.
- [ ] Session splitting strategy reviewed.
- [ ] Scenario isolation strategy approved.
- [ ] Simulation acceptance rules approved.
- [ ] Shared interfaces agreed.
- [ ] Algorithm test cases prepared.
- [ ] Individual responsibilities confirmed.
- [ ] All team members have reviewed this document.

---

## 47. Pending Design Decisions

- Final recovery priority weights.
- Final confidence assessment thresholds.
- Recovery activity duration calculation.
- General academic task priority calculation.
- Detailed prerequisite rules for academic tasks.
- Exact remaining workload accounting.
- Historical session identity and credit handling.
- Final activity splitting policy.
- Preferred study time allocation strategy.
- Complete scheduling input and result contracts.
- Simulation JSON validation structures.
- Simulation source-session matching rules.
- Cross-feature write service interfaces.
- Final algorithm complexity based on implementation.
- Team algorithm design review.

---

## 48. Design Justification

The directed graph provides an appropriate structure
for representing academic prerequisite relationships.

The adjacency list supports efficient graph storage
and traversal for sparse academic dependency graphs.

Kahn's topological sorting algorithm generates valid
learning sequences and supports cycle detection.

Breadth-first search identifies direct and indirect
dependency impacts without repeatedly counting
the same affected topic.

The binary min-heap provides efficient priority-based
selection of academic tasks and recovery activities.

The scheduling engine combines graph dependencies,
priority ordering and available time constraints
to generate feasible academic study plans.

The what-if simulation architecture allows students
to evaluate hypothetical academic changes without
immediately modifying their actual study schedules.

Together, these algorithms support the three
innovative StudyRoute features and provide substantial
individual algorithm development responsibilities.

---

## 49. Reference Documents

- Approved StudyRoute Coursework Proposal
- NIBM PDSA Coursework Assessment Announcement
- [System Architecture](system-architecture.md)
- [Entity Relationship Diagram](entity-relationship-diagram.md)
- [Relational Database Schema](relational-database-schema.md)
- [Data Dictionary](data-dictionary.md)
- [Shared Java Models](shared-java-models.md)
- [REST API Contracts](../api/rest-api-contracts.md)
- [Common UI/UX Design](ui-ux-design.md)
- [Functional Requirements](../requirements/functional-requirements.md)
- [Feature Allocation](../requirements/feature-allocation.md)

---

<div align="center">

**StudyRoute — Algorithm Design and Pseudocode**

Programming, Data Structures and Algorithms

Higher National Diploma in Software Engineering

National Institute of Business Management

</div>
