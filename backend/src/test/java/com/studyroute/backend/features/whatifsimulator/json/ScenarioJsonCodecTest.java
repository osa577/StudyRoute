package com.studyroute.backend.features.whatifsimulator.json;

import static org.junit.jupiter.api.Assertions.*;

import com.studyroute.backend.features.whatifsimulator.algorithm.ActivityKey;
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
import com.studyroute.backend.features.whatifsimulator.json.ScenarioJsonCodec.StoredResult;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScenarioJsonCodecTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);
    private static final Instant T = Instant.parse("2026-12-01T12:30:00Z");

    @Test void changesRoundTrip() {
        var changes = new ScenarioChanges(List.of(7001L),
                List.of(new AvailabilityOverride(DAY, List.of(new AvailabilityPeriod(DAY, 1080, 1140, true))),
                        new AvailabilityOverride(DAY.plusDays(1), List.of())),
                List.of(new DeadlineOverride(2001, T)));
        assertEquals(changes, ScenarioJsonCodec.readChanges(ScenarioJsonCodec.writeChanges(changes)));
    }

    @Test void resultRoundTrip() {
        var comparison = new ScenarioComparison(new PlanSummary(5, 450, 0, 0, 0), new PlanSummary(5, 450, 1, 1, 30),
                new Differences(3, 1, 1, 1, 1),
                List.of(new SessionChange("RESCHEDULED", ActivityKey.topic(1001), "Arrays \"advanced\"", 7001L, T, T.plusSeconds(3600),
                        T.plusSeconds(86400), T.plusSeconds(90000), "Rescheduled due to missed session"),
                        new SessionChange("ADDED", ActivityKey.task(2001), "Task", null, null, null, T, T.plusSeconds(60), "x")),
                List.of("warning\nline"));
        var result = new StoredResult("abc", T, T, T.plusSeconds(7 * 86400), comparison,
                List.of(new UnscheduledActivity(ActivityKey.recovery(4001), "Revise", 30, 15, "INSUFFICIENT_AVAILABILITY", "r")),
                List.of(new ScheduleWarning("DEADLINE_RISK", "m")));
        assertEquals(result, ScenarioJsonCodec.readResult(ScenarioJsonCodec.writeResult(result)));
    }

    @Test void malformedOrTamperedJsonIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ScenarioJsonCodec.readChanges("{"));
        assertThrows(IllegalArgumentException.class, () -> ScenarioJsonCodec.readChanges("{\"missedSessionIds\":[\"1\"]}"));
        assertThrows(IllegalArgumentException.class, () -> ScenarioJsonCodec.readChanges("{\"missedSessionIds\":[-5]}"));
        assertThrows(IllegalArgumentException.class, () -> ScenarioJsonCodec.readChanges(
                "{\"availabilityOverrides\":[{\"availableDate\":\"2026-12-01\",\"periods\":[{\"startMinute\":100,\"endMinute\":50,\"preferred\":true}]}]}"));
        assertThrows(IllegalArgumentException.class, () -> ScenarioJsonCodec.readChanges("{\"a\":1,\"a\":2}"));
        assertThrows(IllegalArgumentException.class, () -> ScenarioJsonCodec.readChanges("{} x"));
    }

    @Test void parserHandlesEscapesAndNesting() {
        assertEquals("a\"b\\cé", SimpleJson.parse("\"a\\\"b\\\\c\\u00e9\""));
        assertEquals(List.of(1L, List.of(), true), SimpleJson.parse(" [1, [], true] "));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("[".repeat(40) + "]".repeat(40)));
    }
}
