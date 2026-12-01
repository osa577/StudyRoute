package com.studyroute.backend.features.whatifsimulator.service;

import com.studyroute.backend.common.model.StudyAvailability;
import com.studyroute.backend.common.model.StudySchedule;
import com.studyroute.backend.common.model.StudySession;
import com.studyroute.backend.features.whatifsimulator.algorithm.ActivityKey;
import com.studyroute.backend.features.whatifsimulator.algorithm.AvailabilityPeriod;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleWarning;
import com.studyroute.backend.features.whatifsimulator.algorithm.UnscheduledActivity;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.ScheduleView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.SessionView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.UnscheduledView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.WarningView;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/** Small stateless helpers shared by the simulator services. */
final class SchedulingSupport {
    static final long MAX_SAFE_ID = 9_007_199_254_740_991L;
    static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Colombo");
    private static final int GRANULARITY_MINUTES = 5;

    private SchedulingSupport() {}

    static ZoneId zone(String timezone) {
        try {
            return timezone == null ? DEFAULT_ZONE : ZoneId.of(timezone);
        } catch (DateTimeException ex) {
            return DEFAULT_ZONE;
        }
    }

    /** Planning starts at the next 5-minute boundary so sessions never begin in the past. */
    static Instant ceilToGranularity(Instant now) {
        Instant minute = now.truncatedTo(ChronoUnit.MINUTES);
        if (minute.isBefore(now)) minute = minute.plus(1, ChronoUnit.MINUTES);
        long epochMinute = minute.getEpochSecond() / 60;
        long remainder = Math.floorMod(epochMinute, GRANULARITY_MINUTES);
        return remainder == 0 ? minute : minute.plus(GRANULARITY_MINUTES - remainder, ChronoUnit.MINUTES);
    }

    static Instant max(Instant a, Instant b) {
        return a.isAfter(b) ? a : b;
    }

    static void requireId(Long id, String field) {
        if (id == null || id <= 0 || id > MAX_SAFE_ID) throw SimulatorException.invalid(field, "Must be a valid identifier");
    }

    static long requireStudent(Long studentId) {
        if (studentId == null || studentId <= 0 || studentId > MAX_SAFE_ID) {
            throw new SimulatorException("AUTHENTICATION_REQUIRED", "Authentication required");
        }
        return studentId;
    }

    static String requireName(String value, String field, int maxLength) {
        String name = value == null ? "" : value.strip();
        if (name.isEmpty() || name.codePointCount(0, name.length()) > maxLength) {
            throw SimulatorException.invalid(field, "Must contain 1 to " + maxLength + " characters");
        }
        return name;
    }

    static String optionalText(String value, String field, int maxLength) {
        if (value == null) return null;
        String text = value.strip();
        if (text.isEmpty()) return null;
        if (text.codePointCount(0, text.length()) > maxLength) {
            throw SimulatorException.invalid(field, "Must not exceed " + maxLength + " characters");
        }
        return text;
    }

    static String truncate(String value, int maxCodePoints) {
        if (value.codePointCount(0, value.length()) <= maxCodePoints) return value;
        return value.substring(0, value.offsetByCodePoints(0, maxCodePoints));
    }

    static AvailabilityPeriod period(StudyAvailability a) {
        return new AvailabilityPeriod(a.availableDate(), a.startMinute(), a.endMinute(), a.preferred());
    }

    static List<AvailabilityPeriod> periods(List<StudyAvailability> rows) {
        List<AvailabilityPeriod> result = new ArrayList<>(rows.size());
        for (StudyAvailability row : rows) result.add(period(row));
        return result;
    }

    static ActivityKey key(Long topicId, Long taskId, Long recoveryItemId) {
        if (topicId != null) return ActivityKey.topic(topicId);
        if (taskId != null) return ActivityKey.task(taskId);
        return ActivityKey.recovery(recoveryItemId);
    }

    static ActivityKey key(StudySession session) {
        return key(session.topicId(), session.taskId(), session.recoveryItemId());
    }

    static String title(Map<ActivityKey, String> titles, ActivityKey key) {
        String title = titles.get(key);
        if (title != null) return title;
        return switch (key.type()) {
            case TOPIC -> "Topic #" + key.id();
            case ACADEMIC_TASK -> "Academic task #" + key.id();
            case RECOVERY_ITEM -> "Recovery activity #" + key.id();
        };
    }

    static ScheduleView view(StudySchedule s) {
        return new ScheduleView(s.scheduleId(), s.scheduleName(), s.startDate(), s.endDate(), s.scheduleStatus().name(),
                s.version(), s.generatedAt(), s.updatedAt());
    }

    static SessionView view(StudySession s, Map<ActivityKey, String> titles) {
        ActivityKey key = key(s);
        return new SessionView(s.sessionId(), s.scheduleId(), s.topicId(), s.taskId(), s.recoveryItemId(),
                key.type().name(), title(titles, key), s.startsAt(), s.endsAt(), s.durationMinutes(),
                s.sessionStatus().name(), s.completedAt());
    }

    static List<UnscheduledView> unscheduled(List<UnscheduledActivity> items) {
        List<UnscheduledView> result = new ArrayList<>(items.size());
        for (UnscheduledActivity u : items) {
            result.add(new UnscheduledView(u.activity().type().name(), u.activity().id(), u.title(), u.remainingMinutes(),
                    u.scheduledMinutes(), u.reasonCode(), u.reason()));
        }
        return result;
    }

    static List<WarningView> warnings(List<ScheduleWarning> items) {
        List<WarningView> result = new ArrayList<>(items.size());
        for (ScheduleWarning w : items) result.add(new WarningView(w.code(), w.message()));
        return result;
    }

    /** SHA-256 over canonical lines; used to detect that academic inputs changed after a simulation. */
    static String fingerprint(List<String> parts) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (String part : parts) {
                digest.update(part.getBytes(StandardCharsets.UTF_8));
                digest.update((byte) '\n');
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
