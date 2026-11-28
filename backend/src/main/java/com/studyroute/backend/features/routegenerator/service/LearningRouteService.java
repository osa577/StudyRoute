package com.studyroute.backend.features.routegenerator.service;

import com.studyroute.backend.common.model.Topic;
import com.studyroute.backend.common.model.TopicPrerequisite;
import com.studyroute.backend.features.routegenerator.algorithm.*;
import com.studyroute.backend.features.routegenerator.repository.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import static com.studyroute.backend.features.routegenerator.service.RouteServiceException.*;

/** Reads a consistent academic snapshot; route generation never writes to the database. */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class LearningRouteService {
    private final TopicRepository topics;
    private final SubjectRepository subjects;
    private final TopicPrerequisiteRepository edges;
    private final RouteDataRepository data;
    public LearningRouteService(TopicRepository topics, SubjectRepository subjects, TopicPrerequisiteRepository edges, RouteDataRepository data) {
        this.topics = topics; this.subjects = subjects; this.edges = edges; this.data = data;
    }
    public record RouteItem(int position, long topicId, String topicName, int estimatedMinutes) {}
    public record BlockedTopic(long topicId, List<Long> missingPrerequisiteIds) {
        public BlockedTopic { missingPrerequisiteIds = List.copyOf(missingPrerequisiteIds); }
    }
    public record RouteResult(boolean valid, boolean hasCycle, int totalTopics, int completedTopics,
                              List<RouteItem> recommendedOrder, List<Long> eligibleTopics,
                              List<BlockedTopic> blockedTopics, List<Long> inconsistentCompletedTopics) {
        public RouteResult {
            recommendedOrder = List.copyOf(recommendedOrder); eligibleTopics = List.copyOf(eligibleTopics);
            blockedTopics = List.copyOf(blockedTopics); inconsistentCompletedTopics = List.copyOf(inconsistentCompletedTopics);
        }
    }
    public record GraphNode(long topicId, String topicName) {}
    public record GraphEdge(long prerequisiteTopicId, long dependentTopicId) {}
    public record GraphResult(List<GraphNode> nodes, List<GraphEdge> edges) {
        public GraphResult { nodes = List.copyOf(nodes); edges = List.copyOf(edges); }
    }
    public record GraphValidation(boolean valid, boolean hasCycle) {}
    private record Snapshot(List<Topic> topics, List<TopicPrerequisite> edges) {
        List<GraphBuilder.Prerequisite> algorithmEdges() {
            return edges.stream().map(e -> new GraphBuilder.Prerequisite(e.prerequisiteTopicId(), e.dependentTopicId())).toList();
        }
        DirectedGraph graph() { return new GraphBuilder().build(topics.stream().map(Topic::topicId).toList(), algorithmEdges()); }
    }
    private Snapshot snapshot(long studentId) {
        requireId(studentId);
        return new Snapshot(topics.findAllByStudentId(studentId), edges.findAllByStudentId(studentId));
    }
    public GraphResult graph(long studentId) {
        Snapshot s = snapshot(studentId);
        return new GraphResult(s.topics().stream().map(t -> new GraphNode(t.topicId(), t.topicName())).toList(),
                s.edges().stream().map(e -> new GraphEdge(e.prerequisiteTopicId(), e.dependentTopicId())).toList());
    }
    public GraphValidation validate(long studentId) {
        boolean cyclic = new CycleDetector().hasCycle(snapshot(studentId).graph());
        return new GraphValidation(!cyclic, cyclic);
    }
    public RouteResult generate(long studentId, Set<Long> subjectIds, boolean includeCompleted) {
        requireId(studentId);
        if (subjectIds == null || subjectIds.stream().anyMatch(id -> id == null || id <= 0)) throw invalid("Invalid subject IDs");
        Set<Long> selected = Set.copyOf(subjectIds);
        if (!selected.isEmpty()) {
            Set<Long> owned = new HashSet<>();
            subjects.findAllByStudentId(studentId).forEach(s -> owned.add(s.subjectId()));
            if (!owned.containsAll(selected)) throw missing();
        }
        Snapshot s = snapshot(studentId);
        DirectedGraph graph = s.graph();
        if (new CycleDetector().hasCycle(graph)) throw new RouteServiceException("CIRCULAR_DEPENDENCY", "Existing prerequisite graph contains a cycle");
        Set<Long> completed = data.completedTopicIds(studentId);
        var input = s.topics().stream().map(t -> new LearningRouteGenerator.Topic(t.topicId(), t.subjectId())).toList();
        // Ask the existing generator for the full scoped order to calculate counts, then filter display.
        var result = new LearningRouteGenerator().generate(input, s.algorithmEdges(), completed, selected, true);
        Map<Long, Topic> byId = new HashMap<>();
        s.topics().forEach(t -> byId.put(t.topicId(), t));
        int completedCount = 0;
        List<RouteItem> order = new ArrayList<>();
        for (long id : result.learningRoute()) {
            boolean done = completed.contains(id);
            if (done) completedCount++;
            if (includeCompleted || !done) {
                Topic t = byId.get(id);
                order.add(new RouteItem(order.size() + 1, id, t.topicName(), t.estimatedMinutes()));
            }
        }
        EligibilityAnalyzer analyzer = new EligibilityAnalyzer();
        List<BlockedTopic> blocked = new ArrayList<>();
        for (long id : result.blockedTopics()) {
            blocked.add(new BlockedTopic(id, analyzer.getMissingPrerequisites(graph, id, completed)));
        }
        return new RouteResult(true, false, result.learningRoute().size(), completedCount, order,
                result.eligibleTopics(), blocked, result.inconsistentCompletedTopics());
    }
}
