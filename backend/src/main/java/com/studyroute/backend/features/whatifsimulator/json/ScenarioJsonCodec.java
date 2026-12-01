package com.studyroute.backend.features.whatifsimulator.json;

import com.studyroute.backend.features.whatifsimulator.algorithm.ActivityKey;
import com.studyroute.backend.features.whatifsimulator.algorithm.ActivityType;
import com.studyroute.backend.features.whatifsimulator.algorithm.AvailabilityPeriod;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScenarioChanges;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScenarioChanges.AvailabilityOverride;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScenarioChanges.DeadlineOverride;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleComparator.Differences;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleComparator.PlanSummary;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleComparator.ScenarioComparison;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleComparator.SessionChange;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleWarning;
import com.studyroute.backend.features.whatifsimulator.algorithm.UnscheduledActivity;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Converts typed scenario data to and from the JSON columns. Every read is fully validated. */
public final class ScenarioJsonCodec {
    private ScenarioJsonCodec() {}

    /** Persisted outcome of a generation run (result_summary_json). */
    public record StoredResult(
            String fingerprint,
            Instant generatedAt,
            Instant planningStart,
            Instant planningEnd,
            ScenarioComparison comparison,
            List<UnscheduledActivity> unscheduledActivities,
            List<ScheduleWarning> warnings
    ) {}

    // ---------- changes_json ----------

    public static String writeChanges(ScenarioChanges changes) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("missedSessionIds", new ArrayList<Object>(changes.missedSessionIds()));
        List<Object> overrides = new ArrayList<>();
        for (AvailabilityOverride override : changes.availabilityOverrides()) {
            List<Object> periods = new ArrayList<>();
            for (AvailabilityPeriod period : override.periods()) {
                Map<String, Object> p = new LinkedHashMap<>();
                p.put("startMinute", period.startMinute());
                p.put("endMinute", period.endMinute());
                p.put("preferred", period.preferred());
                periods.add(p);
            }
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("availableDate", override.date().toString());
            o.put("periods", periods);
            overrides.add(o);
        }
        root.put("availabilityOverrides", overrides);
        List<Object> deadlines = new ArrayList<>();
        for (DeadlineOverride override : changes.deadlineOverrides()) {
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("taskId", override.taskId());
            d.put("newDeadline", override.newDeadline().toString());
            deadlines.add(d);
        }
        root.put("deadlineOverrides", deadlines);
        return SimpleJson.write(root);
    }

    public static ScenarioChanges readChanges(String json) {
        Map<String, Object> root = object(SimpleJson.parse(json), "changes");
        List<Long> missed = new ArrayList<>();
        for (Object id : list(root.get("missedSessionIds"), "missedSessionIds")) missed.add(positiveLong(id, "missedSessionIds"));
        List<AvailabilityOverride> overrides = new ArrayList<>();
        for (Object item : list(root.get("availabilityOverrides"), "availabilityOverrides")) {
            Map<String, Object> o = object(item, "availabilityOverrides");
            LocalDate date = date(o.get("availableDate"), "availableDate");
            List<AvailabilityPeriod> periods = new ArrayList<>();
            for (Object periodItem : list(o.get("periods"), "periods")) {
                Map<String, Object> p = object(periodItem, "periods");
                periods.add(new AvailabilityPeriod(date, integer(p.get("startMinute"), "startMinute"),
                        integer(p.get("endMinute"), "endMinute"), bool(p.get("preferred"), "preferred")));
            }
            overrides.add(new AvailabilityOverride(date, periods));
        }
        List<DeadlineOverride> deadlines = new ArrayList<>();
        for (Object item : list(root.get("deadlineOverrides"), "deadlineOverrides")) {
            Map<String, Object> d = object(item, "deadlineOverrides");
            deadlines.add(new DeadlineOverride(positiveLong(d.get("taskId"), "taskId"), instant(d.get("newDeadline"), "newDeadline")));
        }
        return new ScenarioChanges(missed, overrides, deadlines);
    }

    // ---------- result_summary_json ----------

    public static String writeResult(StoredResult result) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("fingerprint", result.fingerprint());
        root.put("generatedAt", result.generatedAt().toString());
        root.put("planningStart", result.planningStart().toString());
        root.put("planningEnd", result.planningEnd().toString());
        ScenarioComparison c = result.comparison();
        Map<String, Object> comparison = new LinkedHashMap<>();
        comparison.put("original", summary(c.original()));
        comparison.put("simulated", summary(c.simulated()));
        Map<String, Object> differences = new LinkedHashMap<>();
        differences.put("unchangedSessions", c.differences().unchangedSessions());
        differences.put("rescheduledSessions", c.differences().rescheduledSessions());
        differences.put("addedSessions", c.differences().addedSessions());
        differences.put("removedSessions", c.differences().removedSessions());
        differences.put("unscheduledActivities", c.differences().unscheduledActivities());
        comparison.put("differences", differences);
        List<Object> changes = new ArrayList<>();
        for (SessionChange change : c.changes()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("changeType", change.changeType());
            m.put("activityType", change.activity().type().name());
            m.put("activityId", change.activity().id());
            m.put("title", change.title());
            m.put("sourceSessionId", change.sourceSessionId());
            m.put("originalStart", text(change.originalStart()));
            m.put("originalEnd", text(change.originalEnd()));
            m.put("proposedStart", text(change.proposedStart()));
            m.put("proposedEnd", text(change.proposedEnd()));
            m.put("reason", change.reason());
            changes.add(m);
        }
        comparison.put("changes", changes);
        comparison.put("warnings", new ArrayList<Object>(c.warnings()));
        root.put("comparison", comparison);
        List<Object> unscheduled = new ArrayList<>();
        for (UnscheduledActivity u : result.unscheduledActivities()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("activityType", u.activity().type().name());
            m.put("activityId", u.activity().id());
            m.put("title", u.title());
            m.put("remainingMinutes", u.remainingMinutes());
            m.put("scheduledMinutes", u.scheduledMinutes());
            m.put("reasonCode", u.reasonCode());
            m.put("reason", u.reason());
            unscheduled.add(m);
        }
        root.put("unscheduledActivities", unscheduled);
        List<Object> warnings = new ArrayList<>();
        for (ScheduleWarning w : result.warnings()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", w.code());
            m.put("message", w.message());
            warnings.add(m);
        }
        root.put("warnings", warnings);
        return SimpleJson.write(root);
    }

    public static StoredResult readResult(String json) {
        Map<String, Object> root = object(SimpleJson.parse(json), "result");
        Map<String, Object> c = object(root.get("comparison"), "comparison");
        Map<String, Object> d = object(c.get("differences"), "differences");
        Differences differences = new Differences(integer(d.get("unchangedSessions"), "unchangedSessions"),
                integer(d.get("rescheduledSessions"), "rescheduledSessions"), integer(d.get("addedSessions"), "addedSessions"),
                integer(d.get("removedSessions"), "removedSessions"), integer(d.get("unscheduledActivities"), "unscheduledActivities"));
        List<SessionChange> changes = new ArrayList<>();
        for (Object item : list(c.get("changes"), "changes")) {
            Map<String, Object> m = object(item, "changes");
            Object source = m.get("sourceSessionId");
            changes.add(new SessionChange(string(m.get("changeType"), "changeType"), key(m), string(m.get("title"), "title"),
                    source == null ? null : positiveLong(source, "sourceSessionId"),
                    optionalInstant(m.get("originalStart")), optionalInstant(m.get("originalEnd")),
                    optionalInstant(m.get("proposedStart")), optionalInstant(m.get("proposedEnd")),
                    string(m.get("reason"), "reason")));
        }
        List<String> comparisonWarnings = new ArrayList<>();
        for (Object item : list(c.get("warnings"), "warnings")) comparisonWarnings.add(string(item, "warnings"));
        ScenarioComparison comparison = new ScenarioComparison(readSummary(c.get("original")), readSummary(c.get("simulated")),
                differences, changes, comparisonWarnings);
        List<UnscheduledActivity> unscheduled = new ArrayList<>();
        for (Object item : list(root.get("unscheduledActivities"), "unscheduledActivities")) {
            Map<String, Object> m = object(item, "unscheduledActivities");
            unscheduled.add(new UnscheduledActivity(key(m), string(m.get("title"), "title"),
                    integer(m.get("remainingMinutes"), "remainingMinutes"), integer(m.get("scheduledMinutes"), "scheduledMinutes"),
                    string(m.get("reasonCode"), "reasonCode"), string(m.get("reason"), "reason")));
        }
        List<ScheduleWarning> warnings = new ArrayList<>();
        for (Object item : list(root.get("warnings"), "warnings")) {
            Map<String, Object> m = object(item, "warnings");
            warnings.add(new ScheduleWarning(string(m.get("code"), "code"), string(m.get("message"), "message")));
        }
        return new StoredResult(string(root.get("fingerprint"), "fingerprint"), instant(root.get("generatedAt"), "generatedAt"),
                instant(root.get("planningStart"), "planningStart"), instant(root.get("planningEnd"), "planningEnd"),
                comparison, unscheduled, warnings);
    }

    private static Map<String, Object> summary(PlanSummary s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalSessions", s.totalSessions());
        m.put("scheduledMinutes", s.scheduledMinutes());
        m.put("deadlineConflicts", s.deadlineConflicts());
        m.put("unscheduledActivities", s.unscheduledActivities());
        m.put("unscheduledMinutes", s.unscheduledMinutes());
        return m;
    }

    private static PlanSummary readSummary(Object value) {
        Map<String, Object> m = object(value, "summary");
        return new PlanSummary(integer(m.get("totalSessions"), "totalSessions"), longValue(m.get("scheduledMinutes"), "scheduledMinutes"),
                integer(m.get("deadlineConflicts"), "deadlineConflicts"), integer(m.get("unscheduledActivities"), "unscheduledActivities"),
                longValue(m.get("unscheduledMinutes"), "unscheduledMinutes"));
    }

    // ---------- strict field readers ----------

    private static ActivityKey key(Map<String, Object> m) {
        String type = string(m.get("activityType"), "activityType");
        try {
            return new ActivityKey(ActivityType.valueOf(type), positiveLong(m.get("activityId"), "activityId"));
        } catch (IllegalArgumentException ex) {
            throw invalid("activityType");
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> object(Object value, String field) {
        if (!(value instanceof Map<?, ?>)) throw invalid(field);
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> list(Object value, String field) {
        if (value == null) return List.of();
        if (!(value instanceof List<?>)) throw invalid(field);
        return (List<Object>) value;
    }

    private static String string(Object value, String field) {
        if (!(value instanceof String s)) throw invalid(field);
        return s;
    }

    private static boolean bool(Object value, String field) {
        if (!(value instanceof Boolean b)) throw invalid(field);
        return b;
    }

    private static long longValue(Object value, String field) {
        if (!(value instanceof Long l)) throw invalid(field);
        return l;
    }

    private static long positiveLong(Object value, String field) {
        long l = longValue(value, field);
        if (l <= 0) throw invalid(field);
        return l;
    }

    private static int integer(Object value, String field) {
        long l = longValue(value, field);
        if (l < Integer.MIN_VALUE || l > Integer.MAX_VALUE) throw invalid(field);
        return (int) l;
    }

    private static LocalDate date(Object value, String field) {
        try {
            return LocalDate.parse(string(value, field));
        } catch (DateTimeParseException ex) {
            throw invalid(field);
        }
    }

    private static Instant instant(Object value, String field) {
        try {
            return Instant.parse(string(value, field));
        } catch (DateTimeParseException ex) {
            throw invalid(field);
        }
    }

    private static Instant optionalInstant(Object value) {
        return value == null ? null : instant(value, "timestamp");
    }

    private static String text(Instant instant) {
        return instant == null ? null : instant.toString();
    }

    private static IllegalArgumentException invalid(String field) {
        return new IllegalArgumentException("Invalid stored scenario field: " + field);
    }
}
