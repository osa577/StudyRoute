package com.studyroute.backend.features.routegenerator.algorithm;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Standalone, dependency-free exploratory benchmark; not a JUnit test. */
public final class RouteGeneratorBenchmark {
    private static final int WARMUPS = 8;
    private static final int SAMPLES = 20;
    private static final int[] SIZES = {100, 500, 1_000, 5_000, 10_000};
    private static final String[] OPERATIONS = {
        "graph_build", "topological_sort", "cycle_detection_dag", "route_generation"
    };
    private static final GraphBuilder BUILDER = new GraphBuilder();
    private static final TopologicalSorter SORTER = new TopologicalSorter();
    private static final CycleDetector DETECTOR = new CycleDetector();
    private static final LearningRouteGenerator GENERATOR = new LearningRouteGenerator();

    private record Fixture(List<Long> ids,
                           List<LearningRouteGenerator.Topic> topics,
                           List<GraphBuilder.Prerequisite> edges,
                           Set<Long> completed,
                           DirectedGraph graph) {}

    private RouteGeneratorBenchmark() {}

    public static void main(String[] args) throws IOException {
        Path output = Path.of(args.length == 0 ? "target" : args[0]);
        Files.createDirectories(output);
        System.out.println("StudyRoute | exploratory in-memory algorithm benchmark");
        System.out.println("Java: " + System.getProperty("java.version")
                + " | VM: " + System.getProperty("java.vm.name"));
        System.out.println("OS: " + System.getProperty("os.name") + " " + System.getProperty("os.arch")
                + " | logical processors: " + Runtime.getRuntime().availableProcessors());
        System.out.println("Warm-ups: " + WARMUPS + " | samples per operation: " + SAMPLES);
        System.out.println("Times in milliseconds; graph inputs prepared before measurement.");
        System.out.printf(Locale.ROOT, "%-10s %7s %8s %12s %12s %12s %12s%n",
                "Shape", "Topics", "Edges", "Build med", "Sort med", "Cycle med", "Route med");

        StringBuilder summary = new StringBuilder(
                "shape,vertices,edges,operation,warmups,samples,median_ms,p95_ms,min_ms,max_ms\n");
        StringBuilder raw = new StringBuilder("shape,vertices,edges,operation,sample,elapsed_ns\n");
        for (int size : SIZES) {
            for (int fanout : new int[]{1, 3}) {
                String shape = fanout == 1 ? "chain" : "branching";
                Fixture fixture = fixture(size, fanout);
                for (int i = 0; i < WARMUPS; i++) {
                    for (int op = 0; op < OPERATIONS.length; op++) measure(fixture, op);
                }
                long[][] times = new long[OPERATIONS.length][SAMPLES];
                for (int sample = 0; sample < SAMPLES; sample++) {
                    // Rotate operation order to reduce a fixed-order measurement bias.
                    for (int offset = 0; offset < OPERATIONS.length; offset++) {
                        int op = (sample + offset) % OPERATIONS.length;
                        long elapsed = measure(fixture, op);
                        times[op][sample] = elapsed;
                        raw.append(shape).append(',').append(size).append(',')
                                .append(fixture.edges().size()).append(',').append(OPERATIONS[op])
                                .append(',').append(sample + 1).append(',').append(elapsed).append('\n');
                    }
                }
                double[] medians = new double[OPERATIONS.length];
                for (int op = 0; op < OPERATIONS.length; op++) {
                    long[] sorted = times[op].clone();
                    Arrays.sort(sorted);
                    double median = (sorted[(SAMPLES - 1) / 2] / 2.0 + sorted[SAMPLES / 2] / 2.0) / 1_000_000.0;
                    double p95 = millis(sorted[(int) Math.ceil(0.95 * SAMPLES) - 1]);
                    medians[op] = median;
                    summary.append(String.format(Locale.ROOT,
                            "%s,%d,%d,%s,%d,%d,%.6f,%.6f,%.6f,%.6f%n",
                            shape, size, fixture.edges().size(), OPERATIONS[op], WARMUPS, SAMPLES,
                            median, p95, millis(sorted[0]), millis(sorted[SAMPLES - 1])));
                }
                System.out.printf(Locale.ROOT, "%-10s %7d %8d %12.3f %12.3f %12.3f %12.3f%n",
                        shape, size, fixture.edges().size(), medians[0], medians[1], medians[2], medians[3]);
            }
        }
        Path report = output.resolve("route-generator-benchmark.csv");
        Path samples = output.resolve("route-generator-benchmark-samples.csv");
        Files.writeString(report, summary, StandardCharsets.UTF_8);
        Files.writeString(samples, raw, StandardCharsets.UTF_8);
        System.out.println("Benchmark completed: 800 measured operations; result checks passed.");
        System.out.println("Summary CSV: " + report.toAbsolutePath());
        System.out.println("Raw samples CSV: " + samples.toAbsolutePath());
    }

    private static Fixture fixture(int size, int fanout) {
        List<Long> ids = new ArrayList<>();
        List<LearningRouteGenerator.Topic> topics = new ArrayList<>();
        List<GraphBuilder.Prerequisite> edges = new ArrayList<>();
        Set<Long> completed = new HashSet<>();
        for (long id = 1; id <= size; id++) {
            ids.add(id);
            topics.add(new LearningRouteGenerator.Topic(id, 1 + (id - 1) % 4));
            if (id <= size / 4) completed.add(id);
            for (int step = 1; step <= fanout && id + step <= size; step++) {
                edges.add(new GraphBuilder.Prerequisite(id, id + step));
            }
        }
        return new Fixture(ids, topics, edges, completed, BUILDER.build(ids, edges));
    }

    private static long measure(Fixture f, int operation) {
        long start;
        long elapsed;
        switch (operation) {
            case 0 -> {
                start = System.nanoTime();
                DirectedGraph result = BUILDER.build(f.ids(), f.edges());
                elapsed = System.nanoTime() - start;
                require(result.getVertexCount() == f.ids().size()
                        && result.getEdgeCount() == f.edges().size(), "Graph construction");
            }
            case 1 -> {
                start = System.nanoTime();
                TopologicalSorter.Result result = SORTER.sort(f.graph());
                elapsed = System.nanoTime() - start;
                require(!result.hasCycle() && result.order().equals(f.ids()), "Topological order");
            }
            case 2 -> {
                start = System.nanoTime();
                boolean cycle = DETECTOR.hasCycle(f.graph());
                elapsed = System.nanoTime() - start;
                require(!cycle, "Cycle detection on DAG");
            }
            case 3 -> {
                start = System.nanoTime();
                LearningRouteGenerator.Result result = GENERATOR.generate(
                        f.topics(), f.edges(), f.completed(), Set.of(), false);
                elapsed = System.nanoTime() - start;
                int firstIncomplete = f.ids().size() / 4;
                require(result.learningRoute().equals(f.ids().subList(firstIncomplete, f.ids().size()))
                        && result.eligibleTopics().equals(List.of(f.ids().get(firstIncomplete)))
                        && result.blockedTopics().size() == f.ids().size() - firstIncomplete - 1
                        && result.inconsistentCompletedTopics().isEmpty(), "Learning route and eligibility");
            }
            default -> throw new IllegalArgumentException("Unknown operation");
        }
        return elapsed;
    }

    private static double millis(long nanos) {
        return nanos / 1_000_000.0;
    }

    private static void require(boolean valid, String operation) {
        if (!valid) throw new IllegalStateException(operation + " result check failed.");
    }
}
