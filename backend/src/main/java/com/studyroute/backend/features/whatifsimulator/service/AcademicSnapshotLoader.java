package com.studyroute.backend.features.whatifsimulator.service;

import com.studyroute.backend.common.contract.PrerequisiteReader;
import com.studyroute.backend.common.contract.ProgressReader;
import com.studyroute.backend.common.contract.TopicReader;
import com.studyroute.backend.common.model.Topic;
import com.studyroute.backend.common.model.TopicPrerequisite;
import com.studyroute.backend.common.model.TopicProgress;
import com.studyroute.backend.common.model.enums.CompletionStatus;
import com.studyroute.backend.features.whatifsimulator.algorithm.ActivityKey;
import com.studyroute.backend.features.whatifsimulator.algorithm.ActivityPriority;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleWarning;
import com.studyroute.backend.features.whatifsimulator.algorithm.SchedulingActivity;
import com.studyroute.backend.features.whatifsimulator.integration.AcademicTaskSource;
import com.studyroute.backend.features.whatifsimulator.integration.RecoveryActivitySource;
import com.studyroute.backend.features.whatifsimulator.repository.StudyScheduleRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.stereotype.Service;

/**
 * Builds the scheduler's view of a student's academic data from the shared readers and the integration
 * ports. Read-only: it never changes progress, topics, tasks or recovery items. Must be called inside the
 * caller's transaction (after the student lock) so all reads describe one consistent state.
 */
@Service
public class AcademicSnapshotLoader {
    private final TopicReader topics;
    private final PrerequisiteReader prerequisites;
    private final ProgressReader progress;
    private final StudyScheduleRepository schedules;
    private final Optional<AcademicTaskSource> tasks;
    private final Optional<RecoveryActivitySource> recovery;

    public AcademicSnapshotLoader(TopicReader topics, PrerequisiteReader prerequisites, ProgressReader progress,
                                  StudyScheduleRepository schedules, Optional<AcademicTaskSource> tasks,
                                  Optional<RecoveryActivitySource> recovery) {
        this.topics = topics;
        this.prerequisites = prerequisites;
        this.progress = progress;
        this.schedules = schedules;
        this.tasks = tasks;
        this.recovery = recovery;
    }

    /**
     * @param activities        schedulable activities with remaining work
     * @param satisfiedTopicIds topics actually completed, or whose whole estimate has been studied
     * @param titles            display titles for every known activity (including completed topics)
     * @param warnings          e.g. INTEGRATION_PENDING when a requested source is not available yet
     * @param fingerprintParts  canonical lines describing the data, for stale-scenario detection
     */
    public record Snapshot(List<SchedulingActivity> activities, Set<Long> satisfiedTopicIds,
                           Map<ActivityKey, String> titles, List<ScheduleWarning> warnings,
                           List<String> fingerprintParts) {}

    public record Include(boolean topics, boolean tasks, boolean recovery) {
        public static final Include ALL = new Include(true, true, true);
    }

    public Snapshot load(long studentId, Include include) {
        List<Topic> owned = topics.findByStudentId(studentId);
        Map<Long, CompletionStatus> status = new HashMap<>();
        for (TopicProgress row : progress.findStoredByStudentId(studentId)) status.put(row.topicId(), row.completionStatus());
        Map<Long, Set<Long>> prerequisitesOf = new HashMap<>();
        Map<Long, Integer> dependents = new HashMap<>();
        for (TopicPrerequisite edge : prerequisites.findByStudentId(studentId)) {
            prerequisitesOf.computeIfAbsent(edge.dependentTopicId(), k -> new HashSet<>()).add(edge.prerequisiteTopicId());
            dependents.merge(edge.prerequisiteTopicId(), 1, Integer::sum);
        }
        Map<ActivityKey, Integer> credit = schedules.completedMinutesByActivity(studentId);

        List<SchedulingActivity> activities = new ArrayList<>();
        Set<Long> satisfied = new TreeSet<>();
        Map<ActivityKey, String> titles = new HashMap<>();
        List<ScheduleWarning> warnings = new ArrayList<>();

        for (Topic topic : owned) {
            ActivityKey key = ActivityKey.topic(topic.topicId());
            titles.put(key, topic.topicName());
            // Missing progress row = NOT_STARTED (shared convention).
            CompletionStatus current = status.getOrDefault(topic.topicId(), CompletionStatus.NOT_STARTED);
            int remaining = Math.max(0, topic.estimatedMinutes() - credit.getOrDefault(key, 0));
            if (current == CompletionStatus.COMPLETED || remaining == 0) {
                satisfied.add(topic.topicId());
            } else if (include.topics()) {
                activities.add(new SchedulingActivity(key, topic.topicName(), topic.topicId(), remaining, null,
                        ActivityPriority.topicBase(dependents.getOrDefault(topic.topicId(), 0)),
                        prerequisitesOf.getOrDefault(topic.topicId(), Set.of())));
            }
        }

        if (include.tasks()) {
            if (tasks.isEmpty()) {
                warnings.add(new ScheduleWarning("INTEGRATION_PENDING",
                        "Academic tasks are not included yet: the Debt Detector integration is pending."));
            } else {
                for (AcademicTaskSource.TaskActivity task : tasks.get().findSchedulableTasks(studentId)) {
                    ActivityKey key = ActivityKey.task(task.taskId());
                    titles.put(key, task.title());
                    int remaining = Math.max(0, task.estimatedMinutes() - credit.getOrDefault(key, 0));
                    if (remaining == 0) continue;
                    int level = Math.max(1, Math.min(5, task.priorityLevel()));
                    Set<Long> required = task.topicId() == null ? Set.of()
                            : prerequisitesOf.getOrDefault(task.topicId(), Set.of());
                    activities.add(new SchedulingActivity(key, task.title(), task.topicId(), remaining, task.deadline(),
                            ActivityPriority.taskBase(level), required));
                }
            }
        }

        if (include.recovery()) {
            if (recovery.isEmpty()) {
                warnings.add(new ScheduleWarning("INTEGRATION_PENDING",
                        "Recovery activities are not included yet: the Debt Detector integration is pending."));
            } else {
                for (RecoveryActivitySource.RecoveryActivity item : recovery.get().findSchedulableItems(studentId)) {
                    ActivityKey key = ActivityKey.recovery(item.recoveryItemId());
                    titles.put(key, item.title());
                    int remaining = Math.max(0, item.estimatedMinutes() - credit.getOrDefault(key, 0));
                    if (remaining == 0) continue;
                    activities.add(new SchedulingActivity(key, item.title(), item.topicId(), remaining, null,
                            ActivityPriority.recoveryBase(item.priorityKey()),
                            prerequisitesOf.getOrDefault(item.topicId(), Set.of())));
                }
            }
        }

        activities.sort((a, b) -> a.key().compareTo(b.key()));
        List<String> parts = new ArrayList<>();
        for (SchedulingActivity a : activities) {
            parts.add("A|" + a.key() + "|" + a.remainingMinutes() + "|" + a.deadline() + "|" + a.basePriority()
                    + "|" + new TreeSet<>(a.prerequisiteTopicIds()));
        }
        parts.add("S|" + satisfied);
        return new Snapshot(List.copyOf(activities), Set.copyOf(satisfied), Map.copyOf(titles), List.copyOf(warnings),
                List.copyOf(parts));
    }

    /** Display titles of all owned topics plus tasks and recovery items when their sources are available. */
    public Map<ActivityKey, String> titles(long studentId) {
        Map<ActivityKey, String> titles = new HashMap<>();
        for (Topic topic : topics.findByStudentId(studentId)) titles.put(ActivityKey.topic(topic.topicId()), topic.topicName());
        tasks.ifPresent(source -> source.findSchedulableTasks(studentId)
                .forEach(t -> titles.put(ActivityKey.task(t.taskId()), t.title())));
        recovery.ifPresent(source -> source.findSchedulableItems(studentId)
                .forEach(r -> titles.put(ActivityKey.recovery(r.recoveryItemId()), r.title())));
        return Map.copyOf(titles);
    }

    public Optional<AcademicTaskSource> taskSource() {
        return tasks;
    }
}
