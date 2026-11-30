package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;

/**
 * Compares the original plan with a simulated plan (algorithm-design.md section 34).
 *
 * Sessions are matched per activity identity, in chronological order: the i-th original session of an
 * activity is paired with its i-th simulated session. A pair at the same time is UNCHANGED, otherwise
 * RESCHEDULED. Extra simulated sessions are ADDED and extra original sessions are REMOVED. When one
 * original session is split, its first part is RESCHEDULED and the rest ADDED, so workload is compared
 * by minutes and never counted twice.
 *
 * O(S log S) for S original + simulated sessions.
 */
public final class ScheduleComparator {
    private ScheduleComparator() {}

    /** One session of the base schedule that is part of the comparison (PLANNED or MISSED). */
    public record OriginalSession(long sessionId, ActivityKey activity, Instant start, Instant end) {
        public long minutes() { return Duration.between(start, end).toMinutes(); }
    }

    /** Everything the comparison needs, already validated and owned by one student. */
    public record ComparisonInput(
            List<OriginalSession> originalSessions,
            ScheduleResult simulated,
            Map<ActivityKey, SchedulingActivity> originalActivities,
            Map<ActivityKey, SchedulingActivity> simulatedActivities,
            Set<Long> missedSessionIds,
            List<TimeWindow> simulatedWindows,
            Instant planningStart,
            Instant planningEnd
    ) {}

    public record PlanSummary(int totalSessions, long scheduledMinutes, int deadlineConflicts,
                              int unscheduledActivities, long unscheduledMinutes) {}

    public record Differences(int unchangedSessions, int rescheduledSessions, int addedSessions,
                              int removedSessions, int unscheduledActivities) {}

    public record SessionChange(String changeType, ActivityKey activity, String title, Long sourceSessionId,
                                Instant originalStart, Instant originalEnd,
                                Instant proposedStart, Instant proposedEnd, String reason) {}

    public record ScenarioComparison(PlanSummary original, PlanSummary simulated, Differences differences,
                                     List<SessionChange> changes, List<String> warnings) {}

    /** A simulated session with its link to the original session, ready to be stored. */
    public record ProposedSession(PlannedSession session, Long sourceSessionId, String changeType, String changeReason) {}

    public record Outcome(List<ProposedSession> proposals, ScenarioComparison comparison) {}

    public static Outcome compare(ComparisonInput in) {
        Map<ActivityKey, List<OriginalSession>> originalByActivity = new TreeMap<>();
        for (OriginalSession session : in.originalSessions()) {
            originalByActivity.computeIfAbsent(session.activity(), k -> new ArrayList<>()).add(session);
        }
        Map<ActivityKey, List<PlannedSession>> simulatedByActivity = new TreeMap<>();
        for (PlannedSession session : in.simulated().sessions()) {
            simulatedByActivity.computeIfAbsent(session.activity(), k -> new ArrayList<>()).add(session);
        }
        Set<ActivityKey> keys = new HashSet<>(originalByActivity.keySet());
        keys.addAll(simulatedByActivity.keySet());

        Set<ActivityKey> stillUnscheduled = new HashSet<>();
        for (UnscheduledActivity activity : in.simulated().unscheduledActivities()) stillUnscheduled.add(activity.activity());

        List<ProposedSession> proposals = new ArrayList<>();
        List<SessionChange> changes = new ArrayList<>();
        int unchanged = 0, rescheduled = 0, added = 0, removed = 0;

        for (ActivityKey key : new TreeSet<>(keys)) {
            List<OriginalSession> originals = sorted(originalByActivity.getOrDefault(key, List.of()), OriginalSession::start);
            List<PlannedSession> simulated = sorted(simulatedByActivity.getOrDefault(key, List.of()), PlannedSession::start);
            String title = title(key, in);
            int pairs = Math.min(originals.size(), simulated.size());
            for (int i = 0; i < simulated.size(); i++) {
                PlannedSession proposal = simulated.get(i);
                if (i < pairs) {
                    OriginalSession source = originals.get(i);
                    boolean same = source.start().equals(proposal.start()) && source.end().equals(proposal.end())
                            && !in.missedSessionIds().contains(source.sessionId());
                    String type = same ? "UNCHANGED" : "RESCHEDULED";
                    String reason = same ? "Unchanged" : rescheduleReason(source, key, in);
                    if (same) unchanged++; else rescheduled++;
                    proposals.add(new ProposedSession(proposal, source.sessionId(), type, reason));
                    if (!same) changes.add(new SessionChange(type, key, title, source.sessionId(), source.start(),
                            source.end(), proposal.start(), proposal.end(), reason));
                } else {
                    added++;
                    String reason = addedReason(key, in);
                    proposals.add(new ProposedSession(proposal, null, "ADDED", reason));
                    changes.add(new SessionChange("ADDED", key, title, null, null, null,
                            proposal.start(), proposal.end(), reason));
                }
            }
            for (int i = pairs; i < originals.size(); i++) {
                removed++;
                OriginalSession source = originals.get(i);
                String reason = stillUnscheduled.contains(key)
                        ? "No longer fits in the available time; see unscheduled activities."
                        : "Not needed after recalculation; the remaining work fits in other sessions.";
                changes.add(new SessionChange("REMOVED", key, title, source.sessionId(), source.start(), source.end(),
                        null, null, reason));
            }
        }
        proposals.sort(Comparator.comparing(p -> p.session().start()));
        changes.sort(Comparator.comparing((SessionChange c) -> c.proposedStart() != null ? c.proposedStart() : c.originalStart()));

        PlanSummary original = summarizeOriginal(in);
        PlanSummary simulated = summarizeSimulated(in);
        List<String> warnings = new ArrayList<>();
        if (simulated.deadlineConflicts() > original.deadlineConflicts()) {
            warnings.add("The simulated plan has more deadline conflicts than the original plan.");
        }
        if (simulated.unscheduledMinutes() > original.unscheduledMinutes()) {
            warnings.add((simulated.unscheduledMinutes() - original.unscheduledMinutes())
                    + " more minute(s) of study cannot be scheduled than in the original plan.");
        }
        for (ScheduleWarning warning : in.simulated().warnings()) warnings.add(warning.message());

        Differences differences = new Differences(unchanged, rescheduled, added, removed,
                in.simulated().unscheduledActivities().size());
        return new Outcome(List.copyOf(proposals),
                new ScenarioComparison(original, simulated, differences, List.copyOf(changes), List.copyOf(warnings)));
    }

    private static String rescheduleReason(OriginalSession source, ActivityKey key, ComparisonInput in) {
        if (in.missedSessionIds().contains(source.sessionId())) return "Rescheduled due to missed session";
        if (source.start().isBefore(in.planningStart())) return "Rescheduled because the original time passed without completion";
        boolean available = false;
        for (TimeWindow window : in.simulatedWindows()) {
            if (window.contains(source.start(), source.end())) { available = true; break; }
        }
        if (!available) return "Moved because the original time is no longer available";
        SchedulingActivity before = in.originalActivities().get(key);
        SchedulingActivity after = in.simulatedActivities().get(key);
        if (before != null && after != null && !Objects.equals(before.deadline(), after.deadline())) {
            return "Moved due to deadline change";
        }
        return "Shifted by recalculation of the remaining plan";
    }

    private static String addedReason(ActivityKey key, ComparisonInput in) {
        SchedulingActivity before = in.originalActivities().get(key);
        SchedulingActivity after = in.simulatedActivities().get(key);
        if (before != null && after != null && !Objects.equals(before.deadline(), after.deadline())) {
            return "Added to meet the changed deadline";
        }
        return "Additional session for remaining work";
    }

    private static PlanSummary summarizeOriginal(ComparisonInput in) {
        // What the original plan can still deliver: future sessions that are not hypothetically missed.
        long allMinutes = 0;
        Map<ActivityKey, List<OriginalSession>> deliverable = new TreeMap<>();
        for (OriginalSession session : in.originalSessions()) {
            allMinutes += session.minutes();
            if (!session.start().isBefore(in.planningStart()) && !in.missedSessionIds().contains(session.sessionId())) {
                deliverable.computeIfAbsent(session.activity(), k -> new ArrayList<>()).add(session);
            }
        }
        int conflicts = 0, uncovered = 0;
        long uncoveredMinutes = 0;
        for (SchedulingActivity activity : in.originalActivities().values()) {
            long planned = 0, beforeDeadline = 0;
            for (OriginalSession session : deliverable.getOrDefault(activity.key(), List.of())) {
                planned += session.minutes();
                if (activity.deadline() == null || !session.end().isAfter(activity.deadline())) beforeDeadline += session.minutes();
            }
            if (planned < activity.remainingMinutes()) {
                uncovered++;
                uncoveredMinutes += activity.remainingMinutes() - planned;
            }
            if (hasConflict(activity, beforeDeadline, in.planningEnd())) conflicts++;
        }
        return new PlanSummary(in.originalSessions().size(), allMinutes, conflicts, uncovered, uncoveredMinutes);
    }

    private static PlanSummary summarizeSimulated(ComparisonInput in) {
        int conflicts = 0;
        for (SchedulingActivity activity : in.simulatedActivities().values()) {
            long beforeDeadline = 0;
            for (PlannedSession session : in.simulated().sessions()) {
                if (session.activity().equals(activity.key())
                        && (activity.deadline() == null || !session.end().isAfter(activity.deadline()))) {
                    beforeDeadline += session.minutes();
                }
            }
            if (hasConflict(activity, beforeDeadline, in.planningEnd())) conflicts++;
        }
        long unscheduledMinutes = 0;
        for (UnscheduledActivity activity : in.simulated().unscheduledActivities()) unscheduledMinutes += activity.remainingMinutes();
        return new PlanSummary(in.simulated().sessions().size(), in.simulated().scheduledMinutes(), conflicts,
                in.simulated().unscheduledActivities().size(), unscheduledMinutes);
    }

    /** A deadline inside the planning period that the planned minutes before it do not cover. */
    private static boolean hasConflict(SchedulingActivity activity, long minutesBeforeDeadline, Instant planningEnd) {
        return activity.deadline() != null && !activity.deadline().isAfter(planningEnd)
                && minutesBeforeDeadline < activity.remainingMinutes();
    }

    private static String title(ActivityKey key, ComparisonInput in) {
        SchedulingActivity activity = in.simulatedActivities().get(key);
        if (activity == null) activity = in.originalActivities().get(key);
        return activity == null ? key.toString() : activity.title();
    }

    private static <T> List<T> sorted(List<T> items, Function<T, Instant> by) {
        List<T> copy = new ArrayList<>(items);
        copy.sort(Comparator.comparing(by));
        return copy;
    }
}
