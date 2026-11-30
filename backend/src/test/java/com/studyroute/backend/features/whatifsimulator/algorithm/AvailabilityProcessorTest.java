package com.studyroute.backend.features.whatifsimulator.algorithm;

import static com.studyroute.backend.features.whatifsimulator.algorithm.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AvailabilityProcessorTest {

    @Test void detectsOverlapButAllowsAdjacentPeriods() {
        var adjacent = List.of(new AvailabilityPeriod(DAY, 1080, 1140, true), new AvailabilityPeriod(DAY, 1140, 1200, false));
        assertTrue(AvailabilityProcessor.findOverlap(adjacent).isEmpty());
        var overlapping = List.of(new AvailabilityPeriod(DAY, 1080, 1150, true), new AvailabilityPeriod(DAY, 1140, 1200, false));
        assertTrue(AvailabilityProcessor.findOverlap(overlapping).isPresent());
        var otherDay = List.of(new AvailabilityPeriod(DAY, 1080, 1200, true), new AvailabilityPeriod(DAY.plusDays(1), 1080, 1200, true));
        assertTrue(AvailabilityProcessor.findOverlap(otherDay).isEmpty());
    }

    @Test void endOfDayBoundaryMapsToNextMidnight() {
        var windows = AvailabilityProcessor.toWindows(List.of(new AvailabilityPeriod(DAY, 1380, 1440, false)),
                UTC, Instant.MIN, Instant.MAX, List.of());
        assertEquals(1, windows.size());
        assertEquals(Instant.parse("2026-12-02T00:00:00Z"), windows.get(0).end());
    }

    @Test void convertsStudentLocalTimeToUtc() {
        var windows = AvailabilityProcessor.toWindows(List.of(new AvailabilityPeriod(DAY, 1080, 1200, true)),
                ZoneId.of("Asia/Colombo"), Instant.MIN, Instant.MAX, List.of());
        assertEquals(Instant.parse("2026-12-01T12:30:00Z"), windows.get(0).start());
        assertEquals(Instant.parse("2026-12-01T14:30:00Z"), windows.get(0).end());
    }

    @Test void clipsElapsedTimeAndRemovesBlockedSlots() {
        var periods = List.of(new AvailabilityPeriod(DAY, 600, 900, true));          // 10:00-15:00
        var blocked = List.of(window("12:00", "13:00", false));
        var windows = AvailabilityProcessor.toWindows(periods, UTC, at("11:00"), Instant.MAX, blocked);
        assertEquals(List.of(window("11:00", "12:00", true), window("13:00", "15:00", true)), windows);
    }

    @Test void overrideReplacesWholeDayAndEmptyMeansUnavailable() {
        var original = List.of(new AvailabilityPeriod(DAY, 600, 700, false), new AvailabilityPeriod(DAY.plusDays(1), 600, 700, false));
        var result = AvailabilityProcessor.applyOverrides(original, Map.of(DAY, List.of()));
        assertEquals(List.of(new AvailabilityPeriod(DAY.plusDays(1), 600, 700, false)), result);
        assertEquals(2, original.size());
    }

    @Test void subsetAndTotals() {
        var outer = List.of(new AvailabilityPeriod(DAY, 600, 720, false));
        assertTrue(AvailabilityProcessor.isSubsetOf(List.of(new AvailabilityPeriod(DAY, 630, 700, true)), outer));
        assertFalse(AvailabilityProcessor.isSubsetOf(List.of(new AvailabilityPeriod(DAY, 700, 760, true)), outer));
        assertEquals(120, AvailabilityProcessor.totalMinutesOn(outer, DAY));
    }

    @Test void invalidBoundsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new AvailabilityPeriod(DAY, 600, 600, false));
        assertThrows(IllegalArgumentException.class, () -> new AvailabilityPeriod(DAY, -1, 60, false));
        assertThrows(IllegalArgumentException.class, () -> new AvailabilityPeriod(DAY, 0, 1441, false));
    }
}
