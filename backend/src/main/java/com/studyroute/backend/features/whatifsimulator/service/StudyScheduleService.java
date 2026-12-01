package com.studyroute.backend.features.whatifsimulator.service;

import static com.studyroute.backend.features.whatifsimulator.service.SchedulingSupport.*;

import com.studyroute.backend.common.model.StudySchedule;
import com.studyroute.backend.common.model.StudySession;
import com.studyroute.backend.common.model.enums.ScheduleStatus;
import com.studyroute.backend.common.model.enums.SessionStatus;
import com.studyroute.backend.features.whatifsimulator.algorithm.ActivityKey;
import com.studyroute.backend.features.whatifsimulator.algorithm.AvailabilityProcessor;
import com.studyroute.backend.features.whatifsimulator.algorithm.PlannedSession;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleResult;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleValidator;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleWarning;
import com.studyroute.backend.features.whatifsimulator.algorithm.SchedulingInput;
import com.studyroute.backend.features.whatifsimulator.algorithm.SchedulingOperations;
import com.studyroute.backend.features.whatifsimulator.algorithm.TimeWindow;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.FieldError;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.GenerateScheduleRequest;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.GeneratedScheduleView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.ScheduleStatusRequest;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.ScheduleView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.SessionStatusRequest;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.SessionUpdateView;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.SessionView;
import com.studyroute.backend.features.whatifsimulator.repository.StudyAvailabilityRepository;
import com.studyroute.backend.features.whatifsimulator.repository.StudyScheduleRepository;
import com.studyroute.backend.features.whatifsimulator.repository.StudyScheduleRepository.NewSession;
import com.studyroute.backend.features.whatifsimulator.service.AcademicSnapshotLoader.Include;
import com.studyroute.backend.features.whatifsimulator.service.AcademicSnapshotLoader.Snapshot;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Daily/weekly schedule generation (FR-025 to FR-027), activation and session status management.
 * Every write takes the student lock first, then validates versions, so concurrent requests serialize.
 */
@Service
public class StudyScheduleService {
    static final int MAX_SCHEDULE_DAYS = 31;
    private final StudyScheduleRepository schedules;
    private final StudyAvailabilityRepository availability;
    private final AcademicSnapshotLoader snapshots;
    private final SchedulingOperations engine;
    private final SimulatorClock clock;

    public StudyScheduleService(StudyScheduleRepository schedules, StudyAvailabilityRepository availability,
                                AcademicSnapshotLoader snapshots, SchedulingOperations engine, SimulatorClock clock) {
        this.schedules = schedules;
        this.availability = availability;
        this.snapshots = snapshots;
        this.engine = engine;
        this.clock = clock;
    }

    @Transactional
    public GeneratedScheduleView generate(long studentId, GenerateScheduleRequest request) {
        if (request == null) throw SimulatorException.invalid("body", "Request body is required");
        String name = requireName(request.scheduleName(), "scheduleName", 200);
        if (request.startDate() == null) throw SimulatorException.invalid("startDate", "Start date is required");
        if (request.endDate() == null) throw SimulatorException.invalid("endDate", "End date is required");
        if (request.endDate().isBefore(request.startDate())) throw SimulatorException.invalid("endDate", "Must not be before the start date");
        if (ChronoUnit.DAYS.between(request.startDate(), request.endDate()) >= MAX_SCHEDULE_DAYS) {
            throw SimulatorException.invalid("endDate", "A schedule may cover at most 31 days");
        }
        Include include = new Include(!Boolean.FALSE.equals(request.includeLearningTopics()),
                !Boolean.FALSE.equals(request.includeAcademicTasks()), !Boolean.FALSE.equals(request.includeRecoveryActivities()));
        if (!include.topics() && !include.tasks() && !include.recovery()) {
            throw SimulatorException.invalid("includeLearningTopics", "Select at least one kind of activity");
        }
        if (!schedules.lockStudent(studentId)) throw SimulatorException.notFound();

        Instant now = clock.now();
        ZoneId zone = zone(schedules.findTimezone(studentId).orElse(null));
        if (request.endDate().isBefore(LocalDate.ofInstant(now, zone))) {
            throw SimulatorException.invalid("endDate", "The schedule period has already ended");
        }
        Instant planningStart = max(ceilToGranularity(now), AvailabilityProcessor.localInstant(request.startDate(), 0, zone));
        Instant planningEnd = AvailabilityProcessor.localInstant(request.endDate(), 1440, zone);

        Snapshot snapshot = snapshots.load(studentId, include);
        List<TimeWindow> windows = AvailabilityProcessor.toWindows(
                periods(availability.findByDateRange(studentId, request.startDate(), request.endDate())),
                zone, planningStart, planningEnd, List.of());
        SchedulingInput input = new SchedulingInput(windows, snapshot.activities(), snapshot.satisfiedTopicIds(),
                planningEnd, SchedulingInput.DEFAULT_MIN_SESSION_MINUTES);
        ScheduleResult result = engine.generateSchedule(input);
        List<String> violations = ScheduleValidator.validate(result.sessions(), input);
        if (!violations.isEmpty()) throw new IllegalStateException("Generated schedule failed validation");

        long scheduleId = schedules.insertSchedule(studentId, name, request.startDate(), request.endDate(),
                ScheduleStatus.DRAFT, now);
        List<NewSession> rows = new ArrayList<>();
        for (PlannedSession session : result.sessions()) rows.add(NewSession.of(session.activity(), session.start(), session.end()));
        schedules.insertSessions(studentId, scheduleId, rows, now);

        StudySchedule saved = schedules.findById(studentId, scheduleId).orElseThrow(IllegalStateException::new);
        List<ScheduleWarning> warnings = new ArrayList<>(snapshot.warnings());
        warnings.addAll(result.warnings());
        return new GeneratedScheduleView(saved.scheduleId(), saved.scheduleName(), saved.startDate(), saved.endDate(),
                saved.scheduleStatus().name(), saved.version(), sessionViews(studentId, scheduleId, snapshot.titles()),
                unscheduled(result.unscheduledActivities()), warnings(warnings), result.scheduledMinutes());
    }

    @Transactional(readOnly = true)
    public List<ScheduleView> list(long studentId) {
        List<ScheduleView> result = new ArrayList<>();
        for (StudySchedule schedule : schedules.findAll(studentId)) result.add(view(schedule));
        return result;
    }

    @Transactional(readOnly = true)
    public Optional<ScheduleView> active(long studentId) {
        return schedules.findActive(studentId).map(SchedulingSupport::view);
    }

    @Transactional(readOnly = true)
    public ScheduleView get(long studentId, long scheduleId) {
        return view(schedules.findById(studentId, scheduleId).orElseThrow(SimulatorException::notFound));
    }

    @Transactional(readOnly = true)
    public List<SessionView> sessions(long studentId, long scheduleId) {
        schedules.findById(studentId, scheduleId).orElseThrow(SimulatorException::notFound);
        return sessionViews(studentId, scheduleId, snapshots.titles(studentId));
    }

    @Transactional(readOnly = true)
    public SessionView session(long studentId, long sessionId) {
        StudySession session = schedules.findSession(studentId, sessionId).orElseThrow(SimulatorException::notFound);
        return view(session, snapshots.titles(studentId));
    }

    /** DRAFT -> ACTIVE (revalidated, previous active archived atomically), DRAFT/ACTIVE -> ARCHIVED. */
    @Transactional
    public ScheduleView updateStatus(long studentId, long scheduleId, ScheduleStatusRequest request) {
        if (request == null) throw SimulatorException.invalid("body", "Request body is required");
        ScheduleStatus target = parse(ScheduleStatus.class, request.scheduleStatus(), "scheduleStatus");
        if (request.expectedVersion() == null || request.expectedVersion() < 1) {
            throw SimulatorException.invalid("expectedVersion", "Expected version is required");
        }
        if (!schedules.lockStudent(studentId)) throw SimulatorException.notFound();
        StudySchedule schedule = schedules.findById(studentId, scheduleId).orElseThrow(SimulatorException::notFound);
        if (schedule.version() != request.expectedVersion()) {
            throw new SimulatorException("SCHEDULE_CONFLICT", "The schedule has changed. Reload it and try again.");
        }
        ScheduleStatus current = schedule.scheduleStatus();
        boolean allowed = (current == ScheduleStatus.DRAFT && target == ScheduleStatus.ACTIVE)
                || (current != ScheduleStatus.ARCHIVED && target == ScheduleStatus.ARCHIVED);
        if (!allowed) throw SimulatorException.transition("A " + current + " schedule cannot become " + target);

        Instant now = clock.now();
        if (target == ScheduleStatus.ACTIVE) {
            List<String> violations = revalidate(studentId, schedule, now);
            if (!violations.isEmpty()) {
                List<FieldError> details = new ArrayList<>();
                for (String v : violations.subList(0, Math.min(10, violations.size()))) details.add(new FieldError("sessions", v));
                throw new SimulatorException("SCHEDULE_CONFLICT",
                        "The schedule no longer fits your current availability or progress. Generate a new schedule.", details);
            }
            schedules.archiveActive(studentId, scheduleId, now);
        }
        if (schedules.updateStatus(studentId, scheduleId, target, schedule.version(), now) != 1) {
            throw new SimulatorException("SCHEDULE_CONFLICT", "The schedule has changed. Reload it and try again.");
        }
        return get(studentId, scheduleId);
    }

    /** PLANNED -> COMPLETED/MISSED (only once the session has started) or CANCELLED, on the active schedule. */
    @Transactional
    public SessionUpdateView updateSessionStatus(long studentId, long sessionId, SessionStatusRequest request) {
        if (request == null) throw SimulatorException.invalid("body", "Request body is required");
        SessionStatus target = parse(SessionStatus.class, request.sessionStatus(), "sessionStatus");
        if (target == SessionStatus.PLANNED) throw SimulatorException.invalid("sessionStatus", "Must be COMPLETED, MISSED or CANCELLED");
        if (request.expectedScheduleVersion() == null || request.expectedScheduleVersion() < 1) {
            throw SimulatorException.invalid("expectedScheduleVersion", "Expected schedule version is required");
        }
        if (!schedules.lockStudent(studentId)) throw SimulatorException.notFound();
        StudySession session = schedules.findSession(studentId, sessionId).orElseThrow(SimulatorException::notFound);
        StudySchedule schedule = schedules.findById(studentId, session.scheduleId()).orElseThrow(SimulatorException::notFound);
        if (schedule.scheduleStatus() != ScheduleStatus.ACTIVE) {
            throw SimulatorException.transition("Only sessions of the active schedule can be updated");
        }
        if (schedule.version() != request.expectedScheduleVersion()) {
            throw new SimulatorException("SCHEDULE_CONFLICT", "The schedule has changed. Reload it and try again.");
        }
        if (session.sessionStatus() != SessionStatus.PLANNED) {
            throw SimulatorException.transition("A " + session.sessionStatus() + " session cannot change status");
        }
        Instant now = clock.now();
        if (target != SessionStatus.CANCELLED && session.startsAt().isAfter(now)) {
            throw SimulatorException.transition("A session can be marked " + target + " only after it has started");
        }
        if (schedules.updateSessionStatus(studentId, sessionId, target, target == SessionStatus.COMPLETED ? now : null, now) != 1
                || schedules.incrementVersion(studentId, schedule.scheduleId(), schedule.version(), now) != 1) {
            throw new SimulatorException("SCHEDULE_CONFLICT", "The schedule has changed. Reload it and try again.");
        }
        StudySession updated = schedules.findSession(studentId, sessionId).orElseThrow(IllegalStateException::new);
        return new SessionUpdateView(view(updated, snapshots.titles(studentId)), schedule.version() + 1);
    }

    /** Future planned sessions must still respect availability, overlaps, deadlines and prerequisites. */
    private List<String> revalidate(long studentId, StudySchedule schedule, Instant now) {
        ZoneId zone = zone(schedules.findTimezone(studentId).orElse(null));
        Instant start = max(now, AvailabilityProcessor.localInstant(schedule.startDate(), 0, zone));
        Instant end = AvailabilityProcessor.localInstant(schedule.endDate(), 1440, zone);
        List<PlannedSession> future = new ArrayList<>();
        for (StudySession session : schedules.findSessions(studentId, schedule.scheduleId())) {
            if (session.sessionStatus() == SessionStatus.PLANNED && !session.startsAt().isBefore(start)) {
                future.add(new PlannedSession(key(session), session.startsAt(), session.endsAt()));
            }
        }
        if (future.isEmpty()) return List.of();
        Snapshot snapshot = snapshots.load(studentId, Include.ALL);
        List<TimeWindow> windows = AvailabilityProcessor.toWindows(
                periods(availability.findByDateRange(studentId, schedule.startDate(), schedule.endDate())),
                zone, start, end, List.of());
        SchedulingInput input = new SchedulingInput(windows, snapshot.activities(), snapshot.satisfiedTopicIds(), end,
                SchedulingInput.DEFAULT_MIN_SESSION_MINUTES);
        return ScheduleValidator.validate(future, input);
    }

    private List<SessionView> sessionViews(long studentId, long scheduleId,
                                           Map<ActivityKey, String> titles) {
        List<SessionView> result = new ArrayList<>();
        for (StudySession session : schedules.findSessions(studentId, scheduleId)) result.add(view(session, titles));
        return result;
    }

    static <E extends Enum<E>> E parse(Class<E> type, String value, String field) {
        if (value != null) {
            for (E constant : type.getEnumConstants()) if (constant.name().equals(value)) return constant;
        }
        throw SimulatorException.invalid(field, "Unsupported value");
    }
}
