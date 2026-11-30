package com.studyroute.backend.features.whatifsimulator.service;

import static com.studyroute.backend.features.whatifsimulator.service.SchedulingSupport.*;

import com.studyroute.backend.common.model.StudyAvailability;
import com.studyroute.backend.common.model.StudySchedule;
import com.studyroute.backend.common.model.StudySession;
import com.studyroute.backend.common.model.enums.ScheduleStatus;
import com.studyroute.backend.common.model.enums.SessionStatus;
import com.studyroute.backend.features.whatifsimulator.algorithm.ActivityKey;
import com.studyroute.backend.features.whatifsimulator.algorithm.AvailabilityPeriod;
import com.studyroute.backend.features.whatifsimulator.algorithm.AvailabilityProcessor;
import com.studyroute.backend.features.whatifsimulator.algorithm.PlannedSession;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScenarioChanges;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScenarioChanges.AvailabilityOverride;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScenarioChanges.DeadlineOverride;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScenarioProcessor;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScenarioProcessor.ScenarioState;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleComparator;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleComparator.ComparisonInput;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleComparator.OriginalSession;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleComparator.Outcome;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleComparator.PlanSummary;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleComparator.ProposedSession;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleComparator.SessionChange;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleResult;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleValidator;
import com.studyroute.backend.features.whatifsimulator.algorithm.ScheduleWarning;
import com.studyroute.backend.features.whatifsimulator.algorithm.SchedulingActivity;
import com.studyroute.backend.features.whatifsimulator.algorithm.SchedulingInput;
import com.studyroute.backend.features.whatifsimulator.algorithm.SchedulingOperations;
import com.studyroute.backend.features.whatifsimulator.algorithm.TimeWindow;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.*;
import com.studyroute.backend.features.whatifsimulator.integration.AcademicTaskSource;
import com.studyroute.backend.features.whatifsimulator.json.ScenarioJsonCodec;
import com.studyroute.backend.features.whatifsimulator.json.ScenarioJsonCodec.StoredResult;
import com.studyroute.backend.features.whatifsimulator.model.ScenarioStatus;
import com.studyroute.backend.features.whatifsimulator.model.ScenarioType;
import com.studyroute.backend.features.whatifsimulator.model.SimulationScenario;
import com.studyroute.backend.features.whatifsimulator.model.SimulationSession;
import com.studyroute.backend.features.whatifsimulator.repository.SimulationRepository;
import com.studyroute.backend.features.whatifsimulator.repository.SimulationRepository.NewSimulationSession;
import com.studyroute.backend.features.whatifsimulator.repository.StudyAvailabilityRepository;
import com.studyroute.backend.features.whatifsimulator.repository.StudyScheduleRepository;
import com.studyroute.backend.features.whatifsimulator.repository.StudyScheduleRepository.NewSession;
import com.studyroute.backend.features.whatifsimulator.service.AcademicSnapshotLoader.Include;
import com.studyroute.backend.features.whatifsimulator.service.AcademicSnapshotLoader.Snapshot;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * What-If Study Route Simulator (FR-048 to FR-058).
 *
 * Isolation guarantees (FR-057, NFR-012): create, generate and discard write only the simulation_* tables.
 * Real availability, tasks and sessions are read into immutable copies; hypothetical changes are applied to
 * those copies. Only accept() changes real records, inside one transaction, after revalidating that the
 * base schedule version and a fingerprint of all academic inputs are unchanged since generation.
 */
@Service
public class SimulationService {
    static final int MAX_CHANGE_ITEMS = 50;
    static final int MAX_PERIODS_PER_DAY = 12;

    private final SimulationRepository simulations;
    private final StudyScheduleRepository schedules;
    private final StudyAvailabilityRepository availability;
    private final AcademicSnapshotLoader snapshots;
    private final SchedulingOperations engine;
    private final SimulatorClock clock;

    public SimulationService(SimulationRepository simulations, StudyScheduleRepository schedules,
                             StudyAvailabilityRepository availability, AcademicSnapshotLoader snapshots,
                             SchedulingOperations engine, SimulatorClock clock) {
        this.simulations = simulations;
        this.schedules = schedules;
        this.availability = availability;
        this.snapshots = snapshots;
        this.engine = engine;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ queries

    @Transactional(readOnly = true)
    public List<ScenarioView> list(long studentId) {
        List<ScenarioView> result = new ArrayList<>();
        for (SimulationScenario scenario : simulations.findScenarios(studentId)) result.add(view(scenario));
        return result;
    }

    @Transactional(readOnly = true)
    public ScenarioView get(long studentId, long scenarioId) {
        return view(owned(studentId, scenarioId));
    }

    @Transactional(readOnly = true)
    public List<SimulatedSessionView> sessions(long studentId, long scenarioId) {
        owned(studentId, scenarioId);
        return simulatedViews(studentId, scenarioId, snapshots.titles(studentId));
    }

    @Transactional(readOnly = true)
    public ComparisonView comparison(long studentId, long scenarioId) {
        SimulationScenario scenario = owned(studentId, scenarioId);
        if (scenario.resultSummaryJson() == null) {
            throw SimulatorException.transition("Run the simulation before comparing schedules");
        }
        StoredResult stored = readResult(scenario);
        var c = stored.comparison();
        List<ChangeView> changes = new ArrayList<>();
        for (SessionChange change : c.changes()) {
            changes.add(new ChangeView(change.changeType(), change.activity().type().name(), change.activity().id(),
                    change.title(), change.sourceSessionId(), change.originalStart(), change.originalEnd(),
                    change.proposedStart(), change.proposedEnd(), change.reason()));
        }
        var d = c.differences();
        return new ComparisonView(scenario.scenarioId(), scenario.scenarioStatus().name(),
                scenario.scenarioStatus() == ScenarioStatus.ACCEPTED, stored.generatedAt(),
                summary(c.original()), summary(c.simulated()),
                new DifferencesView(d.unchangedSessions(), d.rescheduledSessions(), d.addedSessions(),
                        d.removedSessions(), d.unscheduledActivities()),
                changes, unscheduled(stored.unscheduledActivities()), c.warnings());
    }

    // ------------------------------------------------------------------ create

    @Transactional
    public ScenarioView create(long studentId, CreateScenarioRequest request) {
        if (request == null) throw SimulatorException.invalid("body", "Request body is required");
        requireId(request.baseScheduleId(), "baseScheduleId");
        if (request.baseScheduleVersion() == null || request.baseScheduleVersion() < 1) {
            throw SimulatorException.invalid("baseScheduleVersion", "Base schedule version is required");
        }
        String name = requireName(request.scenarioName(), "scenarioName", 200);
        ScenarioType type = StudyScheduleService.parse(ScenarioType.class, request.scenarioType(), "scenarioType");
        String description = optionalText(request.description(), "description", 2000);
        ScenarioChanges changes = parseChanges(request.changes());
        requireShape(type, changes);

        if (!schedules.lockStudent(studentId)) throw SimulatorException.notFound();
        StudySchedule base = schedules.findById(studentId, request.baseScheduleId()).orElseThrow(SimulatorException::notFound);
        if (base.scheduleStatus() == ScheduleStatus.ARCHIVED) {
            throw SimulatorException.transition("Archived schedules cannot be simulated");
        }
        if (base.version() != request.baseScheduleVersion()) {
            throw SimulatorException.stale("The schedule has changed since it was loaded. Reload it and try again.");
        }
        validateAgainstData(studentId, base, type, changes);

        long id = simulations.insertScenario(studentId, base.scheduleId(), base.version(), name, type, description,
                ScenarioJsonCodec.writeChanges(changes), clock.now());
        return view(simulations.findScenario(studentId, id).orElseThrow(IllegalStateException::new));
    }

    // ------------------------------------------------------------------ generate

    @Transactional
    public GeneratedScenarioView generate(long studentId, long scenarioId) {
        if (!schedules.lockStudent(studentId)) throw SimulatorException.notFound();
        SimulationScenario scenario = owned(studentId, scenarioId);
        if (scenario.scenarioStatus() != ScenarioStatus.DRAFT && scenario.scenarioStatus() != ScenarioStatus.GENERATED) {
            throw SimulatorException.transition("A " + scenario.scenarioStatus() + " scenario cannot be recalculated");
        }
        StudySchedule base = applicableBase(studentId, scenario);
        Instant now = clock.now();
        Run run = simulate(studentId, base, readChanges(scenario), now);

        List<NewSimulationSession> rows = new ArrayList<>();
        for (ProposedSession proposal : run.outcome().proposals()) {
            NewSession s = NewSession.of(proposal.session().activity(), proposal.session().start(), proposal.session().end());
            rows.add(new NewSimulationSession(proposal.sourceSessionId(), s.topicId(), s.taskId(), s.recoveryItemId(),
                    s.startsAt(), s.endsAt(), proposal.changeReason()));
        }
        simulations.deleteSessions(studentId, scenarioId);
        simulations.insertSessions(studentId, scenarioId, rows, now);
        List<ScheduleWarning> warnings = new ArrayList<>(run.snapshot().warnings());
        warnings.addAll(run.result().warnings());
        StoredResult stored = new StoredResult(run.fingerprint(), now, run.planningStart(), run.planningEnd(),
                run.outcome().comparison(), run.result().unscheduledActivities(), warnings);
        if (simulations.markGenerated(studentId, scenarioId, ScenarioJsonCodec.writeResult(stored)) != 1) {
            throw new IllegalStateException("Scenario status changed during generation");
        }
        return new GeneratedScenarioView(scenarioId, ScenarioStatus.GENERATED.name(),
                simulatedViews(studentId, scenarioId, run.snapshot().titles()),
                unscheduled(run.result().unscheduledActivities()), warnings(warnings));
    }

    // ------------------------------------------------------------------ accept / discard

    @Transactional
    public AcceptedScenarioView accept(long studentId, long scenarioId, AcceptScenarioRequest request) {
        if (request == null || request.expectedBaseScheduleVersion() == null || request.expectedBaseScheduleVersion() < 1) {
            throw SimulatorException.invalid("expectedBaseScheduleVersion", "Expected base schedule version is required");
        }
        if (!schedules.lockStudent(studentId)) throw SimulatorException.notFound();
        SimulationScenario scenario = owned(studentId, scenarioId);
        if (scenario.scenarioStatus() != ScenarioStatus.GENERATED) {
            throw SimulatorException.transition(scenario.scenarioStatus() == ScenarioStatus.DRAFT
                    ? "Run the simulation before accepting it" : "A " + scenario.scenarioStatus() + " scenario cannot be accepted");
        }
        StudySchedule base = applicableBase(studentId, scenario);
        if (base.version() != request.expectedBaseScheduleVersion()) {
            throw SimulatorException.stale("The original schedule has changed. Run the simulation again.");
        }
        ScenarioChanges changes = readChanges(scenario);
        if (changes.changesAcademicRecords() && !Boolean.TRUE.equals(request.confirmAcademicChanges())) {
            throw SimulatorException.invalid("confirmAcademicChanges",
                    "Confirm that the hypothetical changes should be applied to your real records");
        }

        Instant now = clock.now();
        StoredResult stored = readResult(scenario);
        Run current = simulate(studentId, base, changes, now);
        if (!current.fingerprint().equals(stored.fingerprint())) {
            throw SimulatorException.stale("Your academic data changed after this simulation. Run the simulation again.");
        }
        List<PlannedSession> proposed = new ArrayList<>();
        for (SimulationSession s : simulations.findSessions(studentId, scenarioId)) {
            if (s.proposedStart().isBefore(now)) {
                throw SimulatorException.stale("Some proposed sessions have already started. Run the simulation again.");
            }
            proposed.add(new PlannedSession(key(s.topicId(), s.taskId(), s.recoveryItemId()), s.proposedStart(), s.proposedEnd()));
        }
        if (!ScheduleValidator.validate(proposed, current.input()).isEmpty()) {
            throw SimulatorException.stale("The proposed schedule is no longer valid. Run the simulation again.");
        }

        // Apply the confirmed hypothetical changes to real records.
        for (Long missedId : changes.missedSessionIds()) {
            StudySession session = schedules.findSession(studentId, missedId).orElseThrow(() ->
                    SimulatorException.stale("A missed session no longer exists. Run the simulation again."));
            if (session.sessionStatus() == SessionStatus.PLANNED) {
                schedules.updateSessionStatus(studentId, missedId, SessionStatus.MISSED, null, now);
            }
        }
        for (AvailabilityOverride override : changes.availabilityOverrides()) {
            availability.deleteByDate(studentId, override.date());
            for (AvailabilityPeriod p : override.periods()) {
                availability.insert(studentId, p.date(), p.startMinute(), p.endMinute(), p.preferred(), now);
            }
        }
        if (changes.hasDeadlineChanges()) {
            AcademicTaskSource tasks = snapshots.taskSource().orElseThrow(() ->
                    SimulatorException.stale("Academic task integration is not available. The scenario cannot be applied."));
            for (DeadlineOverride override : changes.deadlineOverrides()) {
                if (!tasks.updateDeadline(studentId, override.taskId(), override.newDeadline())) {
                    throw SimulatorException.stale("An academic task changed. Run the simulation again.");
                }
            }
        }

        // Create the revised schedule, keep the previous one as history, and activate atomically.
        ZoneId zone = zone(schedules.findTimezone(studentId).orElse(null));
        LocalDate today = LocalDate.ofInstant(now, zone);
        LocalDate start = base.startDate().isAfter(today) ? base.startDate() : today;
        String name = truncate(base.scheduleName() + " (revised: " + scenario.scenarioName() + ")", 200);
        long revisedId = schedules.insertSchedule(studentId, name, start, base.endDate(), ScheduleStatus.ACTIVE, now);
        List<NewSession> rows = new ArrayList<>();
        for (PlannedSession p : proposed) rows.add(NewSession.of(p.activity(), p.start(), p.end()));
        schedules.insertSessions(studentId, revisedId, rows, now);
        schedules.archiveActive(studentId, revisedId, now);
        if (base.scheduleStatus() == ScheduleStatus.DRAFT
                && schedules.updateStatus(studentId, base.scheduleId(), ScheduleStatus.ARCHIVED, base.version(), now) != 1) {
            throw SimulatorException.stale("The original schedule has changed. Run the simulation again.");
        }
        if (simulations.markAccepted(studentId, scenarioId, revisedId, now) != 1) {
            throw SimulatorException.transition("The scenario was already accepted or discarded");
        }
        return new AcceptedScenarioView(scenarioId, ScenarioStatus.ACCEPTED.name(), base.scheduleId(), revisedId, now);
    }

    /** Discard writes only the scenario status; the original schedule and academic data stay unchanged. */
    @Transactional
    public void discard(long studentId, long scenarioId) {
        if (!schedules.lockStudent(studentId)) throw SimulatorException.notFound();
        SimulationScenario scenario = owned(studentId, scenarioId);
        if (scenario.scenarioStatus() == ScenarioStatus.ACCEPTED || scenario.scenarioStatus() == ScenarioStatus.DISCARDED) {
            throw SimulatorException.transition("A " + scenario.scenarioStatus() + " scenario cannot be discarded");
        }
        if (simulations.markDiscarded(studentId, scenarioId) != 1) {
            throw SimulatorException.transition("The scenario was already accepted or discarded");
        }
    }

    // ------------------------------------------------------------------ simulation core

    /** Everything one simulation run produced; nothing here has been persisted. */
    record Run(Snapshot snapshot, SchedulingInput input, ScheduleResult result, Outcome outcome, String fingerprint,
               Instant planningStart, Instant planningEnd) {}

    /** Builds the independent scenario state, recalculates and compares. Reads only; writes nothing. */
    Run simulate(long studentId, StudySchedule base, ScenarioChanges changes, Instant now) {
        ZoneId zone = zone(schedules.findTimezone(studentId).orElse(null));
        Instant planningStart = max(ceilToGranularity(now), AvailabilityProcessor.localInstant(base.startDate(), 0, zone));
        Instant planningEnd = AvailabilityProcessor.localInstant(base.endDate(), 1440, zone);
        if (!planningStart.isBefore(planningEnd)) {
            throw SimulatorException.stale("The original schedule period has ended. Generate a new schedule first.");
        }

        Snapshot snapshot = snapshots.load(studentId, Include.ALL);
        List<StudyAvailability> actualRows = availability.findByDateRange(studentId, base.startDate(), base.endDate());
        List<StudySession> baseSessions = schedules.findSessions(studentId, base.scheduleId());

        Set<Long> missed = new HashSet<>(changes.missedSessionIds());
        List<TimeWindow> missedSlots = new ArrayList<>();
        List<OriginalSession> originals = new ArrayList<>();
        for (StudySession session : baseSessions) {
            if (missed.contains(session.sessionId())) missedSlots.add(new TimeWindow(session.startsAt(), session.endsAt(), false));
            if (session.sessionStatus() == SessionStatus.PLANNED || session.sessionStatus() == SessionStatus.MISSED) {
                originals.add(new OriginalSession(session.sessionId(), key(session), session.startsAt(), session.endsAt()));
            }
        }

        ScenarioState state = ScenarioProcessor.apply(periods(actualRows), snapshot.activities(), changes, missedSlots);
        List<TimeWindow> windows = AvailabilityProcessor.toWindows(state.periods(), zone, planningStart, planningEnd,
                state.blockedWindows());
        SchedulingInput input = new SchedulingInput(windows, state.activities(), snapshot.satisfiedTopicIds(), planningEnd,
                SchedulingInput.DEFAULT_MIN_SESSION_MINUTES);
        ScheduleResult result = engine.generateSchedule(input);
        if (!ScheduleValidator.validate(result.sessions(), input).isEmpty()) {
            throw new IllegalStateException("Simulated schedule failed validation");
        }
        Outcome outcome = ScheduleComparator.compare(new ComparisonInput(originals, result, byKey(snapshot.activities()),
                byKey(state.activities()), missed, windows, planningStart, planningEnd));

        // Fingerprint of the REAL inputs only (never the hypothetical ones), to detect stale scenarios.
        List<String> parts = new ArrayList<>(snapshot.fingerprintParts());
        for (StudyAvailability row : actualRows) {
            parts.add("V|" + row.availableDate() + "|" + row.startMinute() + "|" + row.endMinute() + "|" + row.preferred());
        }
        for (StudySession session : baseSessions) {
            parts.add("B|" + session.sessionId() + "|" + session.sessionStatus() + "|" + session.startsAt() + "|" + session.endsAt());
        }
        parts.add("Z|" + zone + "|" + base.scheduleId() + "|" + base.version() + "|" + base.scheduleStatus());
        return new Run(snapshot, input, result, outcome, fingerprint(parts), planningStart, planningEnd);
    }

    // ------------------------------------------------------------------ validation

    static ScenarioChanges parseChanges(ChangesRequest request) {
        if (request == null) throw SimulatorException.invalid("changes", "Changes are required");
        List<Long> missed = new ArrayList<>();
        if (request.missedSessionIds() != null) {
            limit(request.missedSessionIds().size(), "changes.missedSessionIds");
            for (Long id : request.missedSessionIds()) {
                requireId(id, "changes.missedSessionIds");
                if (missed.contains(id)) throw SimulatorException.invalid("changes.missedSessionIds", "Duplicate session");
                missed.add(id);
            }
        }
        List<AvailabilityOverride> overrides = new ArrayList<>();
        Set<LocalDate> dates = new HashSet<>();
        if (request.availabilityOverrides() != null) {
            limit(request.availabilityOverrides().size(), "changes.availabilityOverrides");
            for (AvailabilityOverrideRequest o : request.availabilityOverrides()) {
                String field = "changes.availabilityOverrides";
                if (o == null || o.availableDate() == null) throw SimulatorException.invalid(field, "Each override needs an availableDate");
                if (!dates.add(o.availableDate())) throw SimulatorException.invalid(field, "Duplicate date " + o.availableDate());
                if (o.periods() == null) throw SimulatorException.invalid(field, "Periods are required (use [] for no study time)");
                if (o.periods().size() > MAX_PERIODS_PER_DAY) throw SimulatorException.invalid(field, "Too many periods on one date");
                List<AvailabilityPeriod> periods = new ArrayList<>();
                for (PeriodRequest p : o.periods()) {
                    if (p == null || p.startMinute() == null || p.endMinute() == null
                            || p.startMinute() < 0 || p.startMinute() > 1439 || p.endMinute() < 1 || p.endMinute() > 1440
                            || p.startMinute() >= p.endMinute()) {
                        throw SimulatorException.invalid(field, "Periods need 0 <= startMinute < endMinute <= 1440");
                    }
                    periods.add(new AvailabilityPeriod(o.availableDate(), p.startMinute(), p.endMinute(),
                            Boolean.TRUE.equals(p.preferred())));
                }
                AvailabilityProcessor.findOverlap(periods).ifPresent(m -> { throw SimulatorException.invalid(field, m); });
                overrides.add(new AvailabilityOverride(o.availableDate(), periods));
            }
        }
        List<DeadlineOverride> deadlines = new ArrayList<>();
        Set<Long> tasks = new HashSet<>();
        if (request.deadlineOverrides() != null) {
            limit(request.deadlineOverrides().size(), "changes.deadlineOverrides");
            for (DeadlineOverrideRequest d : request.deadlineOverrides()) {
                String field = "changes.deadlineOverrides";
                if (d == null) throw SimulatorException.invalid(field, "Invalid deadline change");
                requireId(d.taskId(), field);
                if (d.newDeadline() == null) throw SimulatorException.invalid(field, "newDeadline is required");
                if (!tasks.add(d.taskId())) throw SimulatorException.invalid(field, "Duplicate task");
                deadlines.add(new DeadlineOverride(d.taskId(), d.newDeadline()));
            }
        }
        return new ScenarioChanges(missed, overrides, deadlines);
    }

    /** Each scenario type must contain exactly the kinds of change it describes. */
    static void requireShape(ScenarioType type, ScenarioChanges c) {
        int kinds = (c.hasMissedSessions() ? 1 : 0) + (c.hasAvailabilityChanges() ? 1 : 0) + (c.hasDeadlineChanges() ? 1 : 0);
        boolean ok = switch (type) {
            case MISSED_SESSION -> c.hasMissedSessions() && kinds == 1;
            case REDUCED_AVAILABILITY, INCREASED_AVAILABILITY -> c.hasAvailabilityChanges() && kinds == 1;
            case DEADLINE_CHANGE -> c.hasDeadlineChanges() && kinds == 1;
            case COMBINED -> kinds >= 2;
        };
        if (!ok) {
            throw SimulatorException.invalid("changes", switch (type) {
                case MISSED_SESSION -> "Select at least one missed session and no other changes";
                case REDUCED_AVAILABILITY, INCREASED_AVAILABILITY -> "Provide availability changes only";
                case DEADLINE_CHANGE -> "Provide deadline changes only";
                case COMBINED -> "A combined scenario needs at least two kinds of change";
            });
        }
    }

    private void validateAgainstData(long studentId, StudySchedule base, ScenarioType type, ScenarioChanges changes) {
        Instant now = clock.now();
        ZoneId zone = zone(schedules.findTimezone(studentId).orElse(null));
        LocalDate today = LocalDate.ofInstant(now, zone);

        if (changes.hasMissedSessions()) {
            Map<Long, StudySession> sessions = new HashMap<>();
            for (StudySession s : schedules.findSessions(studentId, base.scheduleId())) sessions.put(s.sessionId(), s);
            for (Long id : changes.missedSessionIds()) {
                StudySession s = sessions.get(id);
                if (s == null || (s.sessionStatus() != SessionStatus.PLANNED && s.sessionStatus() != SessionStatus.MISSED)) {
                    throw SimulatorException.invalid("changes.missedSessionIds",
                            "Only planned or missed sessions of the selected schedule can be simulated as missed");
                }
            }
        }
        if (changes.hasAvailabilityChanges()) {
            List<AvailabilityPeriod> actual = periods(availability.findByDateRange(studentId, base.startDate(), base.endDate()));
            for (AvailabilityOverride o : changes.availabilityOverrides()) {
                String field = "changes.availabilityOverrides";
                if (o.date().isBefore(base.startDate()) || o.date().isAfter(base.endDate())) {
                    throw SimulatorException.invalid(field, o.date() + " is outside the schedule period");
                }
                if (o.date().isBefore(today)) throw SimulatorException.invalid(field, o.date() + " is in the past");
                List<AvailabilityPeriod> current = new ArrayList<>();
                for (AvailabilityPeriod p : actual) if (p.date().equals(o.date())) current.add(p);
                int before = AvailabilityProcessor.totalMinutesOn(current, o.date());
                int after = AvailabilityProcessor.totalMinutesOn(o.periods(), o.date());
                if (type == ScenarioType.REDUCED_AVAILABILITY
                        && (after >= before || !AvailabilityProcessor.isSubsetOf(o.periods(), current))) {
                    throw SimulatorException.invalid(field, "Reduced availability on " + o.date()
                            + " must remove time from the existing periods only");
                }
                if (type == ScenarioType.INCREASED_AVAILABILITY
                        && (after <= before || !AvailabilityProcessor.isSubsetOf(current, o.periods()))) {
                    throw SimulatorException.invalid(field, "Increased availability on " + o.date()
                            + " must keep the existing periods and add time");
                }
            }
        }
        if (changes.hasDeadlineChanges()) {
            AcademicTaskSource tasks = snapshots.taskSource().orElseThrow(() -> SimulatorException.invalid(
                    "changes.deadlineOverrides", "Deadline scenarios need academic tasks; the Debt Detector integration is pending"));
            Set<Long> pending = new HashSet<>();
            for (AcademicTaskSource.TaskActivity task : tasks.findSchedulableTasks(studentId)) pending.add(task.taskId());
            for (DeadlineOverride d : changes.deadlineOverrides()) {
                if (!pending.contains(d.taskId())) {
                    throw SimulatorException.invalid("changes.deadlineOverrides", "Task " + d.taskId() + " is not a pending task");
                }
                if (!d.newDeadline().isAfter(now)) {
                    throw SimulatorException.invalid("changes.deadlineOverrides", "New deadlines must be in the future");
                }
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    private SimulationScenario owned(long studentId, long scenarioId) {
        return simulations.findScenario(studentId, scenarioId).orElseThrow(SimulatorException::notFound);
    }

    /** The base schedule must still exist, not be archived, and have the version the scenario was based on. */
    private StudySchedule applicableBase(long studentId, SimulationScenario scenario) {
        StudySchedule base = schedules.findById(studentId, scenario.baseScheduleId())
                .orElseThrow(() -> SimulatorException.stale("The original schedule no longer exists."));
        if (base.scheduleStatus() == ScheduleStatus.ARCHIVED || base.version() != scenario.baseScheduleVersion()) {
            throw SimulatorException.stale("The original schedule has changed since this scenario was created. "
                    + "Create a new scenario from the current schedule.");
        }
        return base;
    }

    private static ScenarioChanges readChanges(SimulationScenario scenario) {
        try {
            return ScenarioJsonCodec.readChanges(scenario.changesJson());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Stored scenario changes are invalid", ex);
        }
    }

    private static StoredResult readResult(SimulationScenario scenario) {
        try {
            return ScenarioJsonCodec.readResult(scenario.resultSummaryJson());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Stored scenario result is invalid", ex);
        }
    }

    private List<SimulatedSessionView> simulatedViews(long studentId, long scenarioId, Map<ActivityKey, String> titles) {
        List<SimulatedSessionView> result = new ArrayList<>();
        for (SimulationSession s : simulations.findSessions(studentId, scenarioId)) {
            ActivityKey key = key(s.topicId(), s.taskId(), s.recoveryItemId());
            result.add(new SimulatedSessionView(s.simulationSessionId(), s.sourceSessionId(), s.topicId(), s.taskId(),
                    s.recoveryItemId(), key.type().name(), title(titles, key), s.proposedStart(), s.proposedEnd(),
                    Duration.between(s.proposedStart(), s.proposedEnd()).toMinutes(), s.changeReason()));
        }
        return result;
    }

    private static ScenarioView view(SimulationScenario s) {
        ScenarioChanges changes = readChanges(s);
        List<AvailabilityOverrideView> overrides = new ArrayList<>();
        for (AvailabilityOverride o : changes.availabilityOverrides()) {
            List<PeriodView> periods = new ArrayList<>();
            for (AvailabilityPeriod p : o.periods()) periods.add(new PeriodView(p.startMinute(), p.endMinute(), p.preferred()));
            overrides.add(new AvailabilityOverrideView(o.date(), periods));
        }
        List<DeadlineOverrideView> deadlines = new ArrayList<>();
        for (DeadlineOverride d : changes.deadlineOverrides()) deadlines.add(new DeadlineOverrideView(d.taskId(), d.newDeadline()));
        return new ScenarioView(s.scenarioId(), s.baseScheduleId(), s.baseScheduleVersion(), s.scenarioName(),
                s.scenarioType().name(), s.description(), s.scenarioStatus().name(), s.acceptedScheduleId(),
                s.createdAt(), s.acceptedAt(), new ChangesView(changes.missedSessionIds(), overrides, deadlines),
                changes.changesAcademicRecords());
    }

    private static PlanSummaryView summary(PlanSummary s) {
        return new PlanSummaryView(s.totalSessions(), s.scheduledMinutes(), s.deadlineConflicts(),
                s.unscheduledActivities(), s.unscheduledMinutes());
    }

    private static Map<ActivityKey, SchedulingActivity> byKey(List<SchedulingActivity> activities) {
        Map<ActivityKey, SchedulingActivity> map = new HashMap<>();
        for (SchedulingActivity a : activities) map.put(a.key(), a);
        return map;
    }

    private static void limit(int size, String field) {
        if (size > MAX_CHANGE_ITEMS) throw SimulatorException.invalid(field, "At most " + MAX_CHANGE_ITEMS + " items are allowed");
    }
}
