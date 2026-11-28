package com.studyroute.backend.features.routegenerator.algorithm;

import java.util.Collection;
import java.util.Objects;

/** Builds an in-memory candidate graph from topic IDs and prerequisite edges. */
public final class GraphBuilder {
    public record Prerequisite(long prerequisiteTopicId, long dependentTopicId) {}

    public DirectedGraph build(Collection<Long> topicIds,
                               Collection<Prerequisite> prerequisites) {
        Objects.requireNonNull(topicIds, "topicIds");
        Objects.requireNonNull(prerequisites, "prerequisites");
        DirectedGraph graph = new DirectedGraph();
        for (Long topicId : topicIds) {
            graph.addTopic(Objects.requireNonNull(topicId, "topicId"));
        }
        for (Prerequisite edge : prerequisites) {
            Objects.requireNonNull(edge, "prerequisite");
            graph.addPrerequisite(edge.prerequisiteTopicId(), edge.dependentTopicId());
        }
        // A candidate may contain a cycle. Validate before generating a route or saving.
        return graph;
    }
}
