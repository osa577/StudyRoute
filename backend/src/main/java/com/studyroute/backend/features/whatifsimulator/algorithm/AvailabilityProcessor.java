package com.studyroute.backend.features.whatifsimulator.algorithm;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Converts student-local availability into sorted, non-overlapping UTC scheduling windows.
 * Pure functions: inputs are never modified.
 */
public final class AvailabilityProcessor {
    private static final Comparator<AvailabilityPeriod> LOCAL_ORDER = Comparator
            .comparing(AvailabilityPeriod::date)
            .thenComparingInt(AvailabilityPeriod::startMinute)
            .thenComparingInt(AvailabilityPeriod::endMinute);

    private AvailabilityProcessor() {}

    /**
     * Returns a description of the first overlap, or empty if none. Adjacent periods (end == next start)
     * are allowed. O(n log n) for the sort plus one linear scan.
     */
    public static Optional<String> findOverlap(List<AvailabilityPeriod> periods) {
        List<AvailabilityPeriod> sorted = new ArrayList<>(periods);
        sorted.sort(LOCAL_ORDER);
        for (int i = 1; i < sorted.size(); i++) {
            AvailabilityPeriod previous = sorted.get(i - 1);
            AvailabilityPeriod current = sorted.get(i);
            if (previous.date().equals(current.date()) && current.startMinute() < previous.endMinute()) {
                return Optional.of("Availability on " + current.date() + " overlaps between "
                        + clock(current.startMinute()) + " and " + clock(Math.min(previous.endMinute(), current.endMinute())));
            }
        }
        return Optional.empty();
    }

    /**
     * Each overridden date supplies its complete hypothetical availability; an empty list means no study
     * time on that date. Dates without an override keep their original periods.
     */
    public static List<AvailabilityPeriod> applyOverrides(List<AvailabilityPeriod> original,
                                                          Map<LocalDate, List<AvailabilityPeriod>> overrides) {
        List<AvailabilityPeriod> result = new ArrayList<>();
        for (AvailabilityPeriod period : original) {
            if (!overrides.containsKey(period.date())) result.add(period);
        }
        overrides.values().forEach(result::addAll);
        result.sort(LOCAL_ORDER);
        return List.copyOf(result);
    }

    /**
     * Converts local periods to UTC windows, clips them to [notBefore, notAfter), removes blocked intervals
     * (for example hypothetically missed session slots) and sorts chronologically.
     *
     * Complexity: O(P log P + P x B) for P periods and B blocked intervals.
     */
    public static List<TimeWindow> toWindows(List<AvailabilityPeriod> periods, ZoneId zone,
                                             Instant notBefore, Instant notAfter, List<TimeWindow> blocked) {
        List<TimeWindow> windows = new ArrayList<>();
        for (AvailabilityPeriod period : periods) {
            Instant start = localInstant(period.date(), period.startMinute(), zone);
            Instant end = localInstant(period.date(), period.endMinute(), zone);
            if (start.isBefore(notBefore)) start = notBefore;
            if (end.isAfter(notAfter)) end = notAfter;
            if (!start.isBefore(end)) continue;
            List<TimeWindow> pieces = List.of(new TimeWindow(start, end, period.preferred()));
            for (TimeWindow block : blocked) pieces = subtract(pieces, block);
            windows.addAll(pieces);
        }
        windows.sort(Comparator.comparing(TimeWindow::start));
        for (int i = 1; i < windows.size(); i++) {
            if (windows.get(i).start().isBefore(windows.get(i - 1).end())) {
                throw new IllegalArgumentException("Availability windows overlap");
            }
        }
        return List.copyOf(windows);
    }

    /** Minute boundary on a local date; 1440 is midnight at the start of the next day. */
    public static Instant localInstant(LocalDate date, int minute, ZoneId zone) {
        return date.atStartOfDay(zone).plusMinutes(minute).toInstant();
    }

    /** Total available minutes on one date (used for reduced/increased availability validation). */
    public static int totalMinutesOn(List<AvailabilityPeriod> periods, LocalDate date) {
        int total = 0;
        for (AvailabilityPeriod period : periods) if (period.date().equals(date)) total += period.minutes();
        return total;
    }

    /** For periods of a single date: true when every minute of {@code inner} lies inside {@code outer}. */
    public static boolean isSubsetOf(List<AvailabilityPeriod> inner, List<AvailabilityPeriod> outer) {
        Set<Integer> covered = new HashSet<>();
        for (AvailabilityPeriod period : outer) {
            for (int m = period.startMinute(); m < period.endMinute(); m++) covered.add(m);
        }
        for (AvailabilityPeriod period : inner) {
            for (int m = period.startMinute(); m < period.endMinute(); m++) if (!covered.contains(m)) return false;
        }
        return true;
    }

    private static List<TimeWindow> subtract(List<TimeWindow> windows, TimeWindow block) {
        List<TimeWindow> result = new ArrayList<>();
        for (TimeWindow window : windows) {
            if (!window.overlaps(block.start(), block.end())) {
                result.add(window);
                continue;
            }
            if (window.start().isBefore(block.start())) {
                result.add(new TimeWindow(window.start(), block.start(), window.preferred()));
            }
            if (block.end().isBefore(window.end())) {
                result.add(new TimeWindow(block.end(), window.end(), window.preferred()));
            }
        }
        return result;
    }

    static String clock(int minute) {
        return String.format("%02d:%02d", minute / 60, minute % 60);
    }
}
