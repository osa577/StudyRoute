# StudyRoute — Route Generator Performance Analysis

**Evidence supplement | 28 November 2026 | feature/route-generator**

## 1. Evidence validation

The uploaded [summary CSV](route-generator-benchmark.csv) contains 40 unique measurement groups. The [raw samples CSV](route-generator-benchmark-samples.csv) contains 800 measurements, with sample indices 1–20 exactly once per group. All medians, nearest-rank P95 values, minima and maxima were independently recalculated from elapsed nanoseconds and matched the summary exactly. The local terminal reported successful result validation. CSV consistency alone does not independently establish that the benchmark ran on a particular machine.

## 2. Method and environment

Standalone `RouteGeneratorBenchmark.java`, measured with `System.nanoTime()`. Five sizes (100, 500, 1,000, 5,000, 10,000), two DAG shapes, four operations, eight warm-ups and 20 measured samples per group. Fixtures were prepared before timing; measured operation order rotates; correctness checks are outside the timed interval. The first quarter of topics are completed, the subject scope is unrestricted, and completed topics are omitted from the returned route. The chain connects each topic to its successor; the branching graph adds edges to up to the next three topics. Both retain a full successor chain and therefore a unique topological ordering. These are synthetic workloads, not a representative sample of all student graphs.

Reported environment: Windows 11 amd64; Java 26.0.2 HotSpot 64-bit Server VM; eight logical processors; `-Xms128m -Xmx512m`. Maven compilation targets Java 25. No measured CPU model, memory footprint or production infrastructure is inferred.

Median = average of sorted observations 10 and 11; nearest-rank P95 = sorted observation 19 of 20. Times are converted from nanoseconds to milliseconds. With only 20 samples, P95 is a coarse empirical tail statistic, not a guarantee for future requests.

## 3. Core route generation results

| Topics | Chain median | Chain P95 | Branching median | Branching P95 |
|---:|---:|---:|---:|---:|
| 100 | 1.304 | 1.746 | 1.133 | 1.468 |
| 500 | 3.220 | 4.200 | 3.326 | 4.488 |
| 1,000 | 2.974 | 5.495 | 3.049 | 4.077 |
| 5,000 | 20.007 | 32.924 | 15.556 | 20.037 |
| 10,000 | 30.430 | 48.253 | 35.993 | 46.356 |

All times in ms.

![Median and P95 route-generation scaling](route-generation-scaling.png)

![Distribution of raw route-generation observations](route-generation-distributions.png)

At 10,000 topics, the branching graph generated a route in a median 35.993 ms and P95 46.356 ms (min 33.835, max 50.701 ms). The chain median was 30.430 ms and P95 48.253 ms (min 27.508, max 49.139 ms). The branching median is about 18.3% higher, but its P95 is lower in this run; the ordering is not uniform across statistics or sizes. Both P95 values remained below 50 ms at every tested size, although the branching maximum exceeded 50 ms. No latency target was specified in advance.

The branching median increased about 31.8-fold from 100 to 10,000 topics, while the chain median increased about 23.3-fold. The topic count increased 100-fold. Small-size timings are nonmonotonic; do not infer sublinear complexity or claim a speedup from these ratios. JVM optimization, garbage collection and background scheduling may contribute, but the causes were not profiled.

## 4. Largest branching case: operation comparison

| Operation | Median (ms) | P95 (ms) | Min (ms) | Max (ms) |
|---|---:|---:|---:|---:|
| Graph construction | 6.530 | 11.632 | 6.051 | 11.795 |
| Topological sorting | 2.506 | 3.940 | 2.298 | 4.177 |
| Cycle detection (DAG) | 2.372 | 3.651 | 1.970 | 4.762 |
| Core route generation | 35.993 | 46.356 | 33.835 | 50.701 |

![Largest branching graph operations](largest-branching-operations.png)

The complete generator performs several operations, including graph construction, sorting, readiness analysis and scope processing. Individual timings come from separate runs and should not be summed to estimate a full route request. Cycle detection is measured on acyclic inputs, not the rejection path for a cyclic graph.

## 5. Algorithm and data-structure justification

Directed adjacency lists represent many-to-many prerequisites naturally and require O(V + E) structural storage, in contrast with the O(V²) slots of a full adjacency matrix. Kahn’s algorithm visits vertices and edges with in-degree counts and a queue; its expected O(V + E) runtime (assuming expected constant-time hash operations) explains the design choice. The queue is a supporting structure, not a replacement for the graph. Trees and lists cannot directly model arbitrary shared prerequisites without additional relationships; heaps support prioritization rather than dependency validation. These comparisons are analytical, not experimentally measured against alternative implementations. The complete in-memory generator is expected O(V + E) for the current implementation; the service additionally performs per-blocked-topic missing-ancestor traversal, potentially O(B(V + E)) for B blocked topics, excluding database and serialization costs.

## 6. Limitations and future evaluation

- One exploratory JVM process, synthetic acyclic fixtures and 20 observations per group; no independent JVM forks or confidence intervals.
- No database, HTTP, authenticated browser rendering, memory consumption or concurrent throughput measurements.
- The benchmark does not exercise arbitrary DAG topological ties or cyclic detection timing. Advanced correctness and concurrency tests are separate evidence.
- Repeat with independent JVM runs (or a Java microbenchmark harness), varying graph density and completion/scope patterns. Measure full service latency and memory separately. Do not treat observed P95 as a production SLA.

## 7. Full statistical results

All 40 groups are listed below. Values rounded to three decimals for readability; the original CSVs retain six decimals.

| Shape | Topics | Edges | Operation | Median ms | P95 ms | Min ms | Max ms |
|---|---:|---:|---|---:|---:|---:|---:|
| chain | 100 | 99 | Graph construction | 0.233 | 0.343 | 0.122 | 0.524 |
| chain | 100 | 99 | Topological sorting | 0.241 | 0.342 | 0.105 | 0.357 |
| chain | 100 | 99 | Cycle detection (DAG) | 0.244 | 0.278 | 0.112 | 0.302 |
| chain | 100 | 99 | Core route generation | 1.304 | 1.746 | 0.811 | 2.105 |
| branching | 100 | 294 | Graph construction | 0.300 | 0.526 | 0.153 | 0.590 |
| branching | 100 | 294 | Topological sorting | 0.137 | 0.182 | 0.086 | 0.192 |
| branching | 100 | 294 | Cycle detection (DAG) | 0.124 | 0.169 | 0.069 | 0.218 |
| branching | 100 | 294 | Core route generation | 1.133 | 1.468 | 0.868 | 1.728 |
| chain | 500 | 499 | Graph construction | 0.578 | 0.731 | 0.242 | 0.853 |
| chain | 500 | 499 | Topological sorting | 0.406 | 0.591 | 0.184 | 0.812 |
| chain | 500 | 499 | Cycle detection (DAG) | 0.383 | 0.464 | 0.181 | 0.501 |
| chain | 500 | 499 | Core route generation | 3.220 | 4.200 | 1.388 | 6.256 |
| branching | 500 | 1,494 | Graph construction | 0.837 | 0.969 | 0.473 | 1.073 |
| branching | 500 | 1,494 | Topological sorting | 0.585 | 0.967 | 0.432 | 1.243 |
| branching | 500 | 1,494 | Cycle detection (DAG) | 0.592 | 1.144 | 0.467 | 4.089 |
| branching | 500 | 1,494 | Core route generation | 3.326 | 4.488 | 2.245 | 4.758 |
| chain | 1,000 | 999 | Graph construction | 0.647 | 1.087 | 0.263 | 1.108 |
| chain | 1,000 | 999 | Topological sorting | 0.506 | 1.719 | 0.133 | 1.825 |
| chain | 1,000 | 999 | Cycle detection (DAG) | 0.455 | 1.521 | 0.120 | 1.672 |
| chain | 1,000 | 999 | Core route generation | 2.974 | 5.495 | 1.438 | 6.822 |
| branching | 1,000 | 2,994 | Graph construction | 0.583 | 0.925 | 0.516 | 0.981 |
| branching | 1,000 | 2,994 | Topological sorting | 0.274 | 0.752 | 0.190 | 3.169 |
| branching | 1,000 | 2,994 | Cycle detection (DAG) | 0.211 | 0.382 | 0.181 | 0.490 |
| branching | 1,000 | 2,994 | Core route generation | 3.049 | 4.077 | 2.118 | 6.863 |
| chain | 5,000 | 4,999 | Graph construction | 2.213 | 4.366 | 1.345 | 4.515 |
| chain | 5,000 | 4,999 | Topological sorting | 1.199 | 1.910 | 0.742 | 1.981 |
| chain | 5,000 | 4,999 | Cycle detection (DAG) | 1.251 | 2.638 | 0.639 | 9.019 |
| chain | 5,000 | 4,999 | Core route generation | 20.007 | 32.924 | 13.260 | 33.639 |
| branching | 5,000 | 14,994 | Graph construction | 4.231 | 5.617 | 2.997 | 5.806 |
| branching | 5,000 | 14,994 | Topological sorting | 1.319 | 2.293 | 1.041 | 2.334 |
| branching | 5,000 | 14,994 | Cycle detection (DAG) | 1.202 | 2.181 | 0.948 | 2.676 |
| branching | 5,000 | 14,994 | Core route generation | 15.556 | 20.037 | 12.254 | 21.738 |
| chain | 10,000 | 9,999 | Graph construction | 3.152 | 4.870 | 2.575 | 5.112 |
| chain | 10,000 | 9,999 | Topological sorting | 2.366 | 3.407 | 1.655 | 4.129 |
| chain | 10,000 | 9,999 | Cycle detection (DAG) | 1.781 | 2.809 | 1.360 | 3.067 |
| chain | 10,000 | 9,999 | Core route generation | 30.430 | 48.253 | 27.508 | 49.139 |
| branching | 10,000 | 29,994 | Graph construction | 6.530 | 11.632 | 6.051 | 11.795 |
| branching | 10,000 | 29,994 | Topological sorting | 2.506 | 3.940 | 2.298 | 4.177 |
| branching | 10,000 | 29,994 | Cycle detection (DAG) | 2.372 | 3.651 | 1.970 | 4.762 |
| branching | 10,000 | 29,994 | Core route generation | 35.993 | 46.356 | 33.835 | 50.701 |

## 8. Reproduction

From the backend directory, run the existing benchmark (preserve prior results outside `target` before Maven clean):

```powershell
.\mvnw.cmd test-compile
java -Xms128m -Xmx512m -cp "target/classes;target/test-classes" com.studyroute.backend.features.routegenerator.algorithm.RouteGeneratorBenchmark
```

Source evidence: supplied raw and summary CSVs, benchmark source and local terminal screenshot. See the [technical documentation](../route-generator-technical-documentation.md) for architecture, correctness and remaining integration tasks.
