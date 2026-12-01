package com.studyroute.backend.features.routegenerator.service;

import com.studyroute.backend.common.model.Topic;
import com.studyroute.backend.common.model.TopicPrerequisite;
import com.studyroute.backend.features.routegenerator.algorithm.*;
import com.studyroute.backend.features.routegenerator.repository.*;
import java.time.Instant;
import java.util.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import static com.studyroute.backend.features.routegenerator.service.RouteServiceException.*;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class TopicPrerequisiteService {
    private final TopicRepository topics;
    private final TopicPrerequisiteRepository edges;
    private final RouteDataRepository data;
    public TopicPrerequisiteService(TopicRepository topics, TopicPrerequisiteRepository edges, RouteDataRepository data) {
        this.topics = topics; this.edges = edges; this.data = data;
    }
    @Transactional(readOnly = true)
    public List<TopicPrerequisite> findAll(long studentId) { requireId(studentId); return edges.findAllByStudentId(studentId); }
    @Transactional(readOnly = true)
    public List<TopicPrerequisite> findPrerequisites(long studentId, long topicId) {
        requireTopic(studentId, topicId); return edges.findPrerequisites(studentId, topicId);
    }
    @Transactional(readOnly = true)
    public List<TopicPrerequisite> findDependents(long studentId, long topicId) {
        requireTopic(studentId, topicId); return edges.findDependents(studentId, topicId);
    }
    public TopicPrerequisite create(long studentId, long prerequisiteId, long dependentId) {
        requireId(studentId); requireId(prerequisiteId); requireId(dependentId);
        if (prerequisiteId == dependentId) throw invalid("A topic cannot be its own prerequisite");
        lock(studentId);
        requireTopic(studentId, prerequisiteId); requireTopic(studentId, dependentId);
        if (edges.exists(studentId, prerequisiteId, dependentId)) throw duplicate();
        var vertexIds = topics.findAllByStudentId(studentId).stream().map(Topic::topicId).toList();
        var graphEdges = edges.findAllByStudentId(studentId).stream()
                .map(e -> new GraphBuilder.Prerequisite(e.prerequisiteTopicId(), e.dependentTopicId())).toList();
        DirectedGraph graph = new GraphBuilder().build(vertexIds, graphEdges);
        CycleDetector detector = new CycleDetector();
        if (detector.hasCycle(graph)) throw new RouteServiceException("CIRCULAR_DEPENDENCY", "Existing prerequisite graph contains a cycle");
        graph.addPrerequisite(prerequisiteId, dependentId);
        if (detector.hasCycle(graph)) {
            throw new RouteServiceException("CIRCULAR_DEPENDENCY", "The prerequisite would create a cycle", cyclePath(graph, prerequisiteId, dependentId));
        }
        var edge = new TopicPrerequisite(studentId, prerequisiteId, dependentId, Instant.now());
        try { edges.insertValidatedEdge(edge); }
        catch (DuplicateKeyException ex) { throw duplicate(); }
        return edge;
    }
    public void delete(long studentId, long prerequisiteId, long dependentId) {
        requireId(studentId); requireId(prerequisiteId); requireId(dependentId); lock(studentId);
        if (edges.delete(studentId, prerequisiteId, dependentId) == 0) throw missing();
    }
    private void requireTopic(long studentId, long topicId) {
        requireId(studentId); requireId(topicId);
        topics.findById(studentId, topicId).orElseThrow(RouteServiceException::missing);
    }
    private void lock(long studentId) { if (!data.lockStudent(studentId)) throw missing(); }
    // A new cycle must include the inserted edge. BFS locates a path back to its source.
    private static List<Long> cyclePath(DirectedGraph graph, long source, long target) {
        Map<Long, Long> parent = new HashMap<>();
        ArrayDeque<Long> queue = new ArrayDeque<>();
        parent.put(target, target); queue.add(target);
        while (!queue.isEmpty()) {
            long current = queue.remove();
            if (current == source) {
                List<Long> path = new ArrayList<>();
                for (long v = source; v != target; v = parent.get(v)) path.add(v);
                path.add(target); Collections.reverse(path); path.addFirst(source);
                return List.copyOf(path);
            }
            for (long next : graph.getDependents(current)) {
                if (!parent.containsKey(next)) { parent.put(next, current); queue.add(next); }
            }
        }
        return List.of();
    }
}
