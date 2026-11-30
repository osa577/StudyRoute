package com.studyroute.backend.features.whatifsimulator.service;

import com.studyroute.backend.common.contract.PrerequisiteReader;
import com.studyroute.backend.common.contract.ProgressReader;
import com.studyroute.backend.common.contract.TopicReader;
import com.studyroute.backend.common.model.StudyAvailability;
import com.studyroute.backend.common.model.StudySchedule;
import com.studyroute.backend.common.model.StudySession;
import com.studyroute.backend.common.model.Topic;
import com.studyroute.backend.common.model.TopicPrerequisite;
import com.studyroute.backend.common.model.TopicProgress;
import com.studyroute.backend.common.model.enums.ScheduleStatus;
import com.studyroute.backend.common.model.enums.SessionStatus;
import com.studyroute.backend.common.service.ProgressService.ProgressView;
import com.studyroute.backend.features.whatifsimulator.algorithm.ActivityKey;
import com.studyroute.backend.features.whatifsimulator.algorithm.SchedulingEngine;
import com.studyroute.backend.features.whatifsimulator.model.ScenarioStatus;
import com.studyroute.backend.features.whatifsimulator.model.ScenarioType;
import com.studyroute.backend.features.whatifsimulator.model.SimulationScenario;
import com.studyroute.backend.features.whatifsimulator.model.SimulationSession;
import com.studyroute.backend.features.whatifsimulator.repository.SimulationRepository;
import com.studyroute.backend.features.whatifsimulator.repository.StudyAvailabilityRepository;
import com.studyroute.backend.features.whatifsimulator.repository.StudyScheduleRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * In-memory replacements for the simulator repositories and shared readers. No Spring context or
 * database is started; the real services and algorithms run against this fictional data.
 */
final class FakeSimulatorData {
    static final long STUDENT = 1, OTHER = 2;
    static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");
    static final LocalDate DAY = LocalDate.of(2026, 12, 1);

    final Map<Long, StudySchedule> schedules = new TreeMap<>();
    final Map<Long, StudySession> sessions = new TreeMap<>();
    final Map<Long, StudyAvailability> availability = new TreeMap<>();
    final Map<Long, SimulationScenario> scenarios = new TreeMap<>();
    final Map<Long, SimulationSession> simulationSessions = new TreeMap<>();
    final List<Topic> topics = new ArrayList<>();
    final List<TopicPrerequisite> edges = new ArrayList<>();
    final List<TopicProgress> progress = new ArrayList<>();
    long nextId = 1000;
    Instant now = NOW;

    final SimulatorClock clock = new SimulatorClock() {
        @Override public Instant now() { return now; }
    };

    final StudyScheduleRepository scheduleRepo = new StudyScheduleRepository(null) {
        @Override public boolean lockStudent(long studentId) { return studentId == STUDENT || studentId == OTHER; }
        @Override public Optional<String> findTimezone(long studentId) { return Optional.of("UTC"); }
        @Override public Optional<StudySchedule> findById(long studentId, long id) {
            return Optional.ofNullable(schedules.get(id)).filter(s -> s.studentId() == studentId);
        }
        @Override public List<StudySchedule> findAll(long studentId) {
            return schedules.values().stream().filter(s -> s.studentId() == studentId).toList();
        }
        @Override public Optional<StudySchedule> findActive(long studentId) {
            return findAll(studentId).stream().filter(s -> s.scheduleStatus() == ScheduleStatus.ACTIVE).findFirst();
        }
        @Override public long insertSchedule(long studentId, String name, LocalDate start, LocalDate end,
                                             ScheduleStatus status, Instant at) {
            long id = ++nextId;
            schedules.put(id, new StudySchedule(id, studentId, name, start, end, status, 1, at, at));
            return id;
        }
        @Override public int updateStatus(long studentId, long id, ScheduleStatus status, int expected, Instant at) {
            StudySchedule s = findById(studentId, id).orElse(null);
            if (s == null || s.version() != expected) return 0;
            schedules.put(id, new StudySchedule(id, studentId, s.scheduleName(), s.startDate(), s.endDate(), status,
                    s.version() + 1, s.generatedAt(), at));
            return 1;
        }
        @Override public int archiveActive(long studentId, long keepId, Instant at) {
            int n = 0;
            for (StudySchedule s : List.copyOf(schedules.values())) {
                if (s.studentId() == studentId && s.scheduleStatus() == ScheduleStatus.ACTIVE && s.scheduleId() != keepId) {
                    n += updateStatus(studentId, s.scheduleId(), ScheduleStatus.ARCHIVED, s.version(), at);
                }
            }
            return n;
        }
        @Override public int incrementVersion(long studentId, long id, int expected, Instant at) {
            StudySchedule s = findById(studentId, id).orElse(null);
            if (s == null || s.version() != expected) return 0;
            schedules.put(id, new StudySchedule(id, studentId, s.scheduleName(), s.startDate(), s.endDate(),
                    s.scheduleStatus(), s.version() + 1, s.generatedAt(), at));
            return 1;
        }
        @Override public List<StudySession> findSessions(long studentId, long scheduleId) {
            return sessions.values().stream().filter(s -> s.studentId() == studentId && s.scheduleId() == scheduleId)
                    .sorted(Comparator.comparing(StudySession::startsAt)).toList();
        }
        @Override public Optional<StudySession> findSession(long studentId, long id) {
            return Optional.ofNullable(sessions.get(id)).filter(s -> s.studentId() == studentId);
        }
        @Override public void insertSessions(long studentId, long scheduleId, List<NewSession> rows, Instant at) {
            for (NewSession r : rows) {
                long id = ++nextId;
                sessions.put(id, new StudySession(id, studentId, scheduleId, r.topicId(), r.taskId(), r.recoveryItemId(),
                        r.startsAt(), r.endsAt(), SessionStatus.PLANNED, null, at, at));
            }
        }
        @Override public int updateSessionStatus(long studentId, long id, SessionStatus status, Instant completedAt, Instant at) {
            StudySession s = findSession(studentId, id).orElse(null);
            if (s == null || s.sessionStatus() != SessionStatus.PLANNED) return 0;
            sessions.put(id, new StudySession(id, studentId, s.scheduleId(), s.topicId(), s.taskId(), s.recoveryItemId(),
                    s.startsAt(), s.endsAt(), status, completedAt, s.createdAt(), at));
            return 1;
        }
        @Override public Map<ActivityKey, Integer> completedMinutesByActivity(long studentId) {
            Map<ActivityKey, Integer> credit = new HashMap<>();
            for (StudySession s : sessions.values()) {
                if (s.studentId() == studentId && s.sessionStatus() == SessionStatus.COMPLETED) {
                    credit.merge(SchedulingSupport.key(s), (int) s.durationMinutes(), Integer::sum);
                }
            }
            return credit;
        }
    };

    final StudyAvailabilityRepository availabilityRepo = new StudyAvailabilityRepository(null) {
        private List<StudyAvailability> owned(long studentId) {
            return availability.values().stream().filter(a -> a.studentId() == studentId)
                    .sorted(Comparator.comparing(StudyAvailability::availableDate).thenComparingInt(StudyAvailability::startMinute))
                    .toList();
        }
        @Override public List<StudyAvailability> findByDateRange(long studentId, LocalDate from, LocalDate to) {
            return owned(studentId).stream().filter(a -> !a.availableDate().isBefore(from) && !a.availableDate().isAfter(to)).toList();
        }
        @Override public List<StudyAvailability> findAll(long studentId) { return owned(studentId); }
        @Override public Optional<StudyAvailability> findById(long studentId, long id) {
            return Optional.ofNullable(availability.get(id)).filter(a -> a.studentId() == studentId);
        }
        @Override public List<StudyAvailability> findByDate(long studentId, LocalDate date) {
            return owned(studentId).stream().filter(a -> a.availableDate().equals(date)).toList();
        }
        @Override public long insert(long studentId, LocalDate date, int start, int end, boolean preferred, Instant at) {
            long id = ++nextId;
            availability.put(id, new StudyAvailability(id, studentId, date, start, end, preferred, at, at));
            return id;
        }
        @Override public int update(long studentId, long id, LocalDate date, int start, int end, boolean preferred, Instant at) {
            StudyAvailability a = findById(studentId, id).orElse(null);
            if (a == null) return 0;
            availability.put(id, new StudyAvailability(id, studentId, date, start, end, preferred, a.createdAt(), at));
            return 1;
        }
        @Override public int delete(long studentId, long id) {
            return findById(studentId, id).map(a -> { availability.remove(id); return 1; }).orElse(0);
        }
        @Override public int deleteByDate(long studentId, LocalDate date) {
            List<StudyAvailability> rows = findByDate(studentId, date);
            rows.forEach(a -> availability.remove(a.availabilityId()));
            return rows.size();
        }
    };

    final SimulationRepository simulationRepo = new SimulationRepository(null) {
        @Override public long insertScenario(long studentId, long baseId, int version, String name, ScenarioType type,
                                             String description, String changesJson, Instant at) {
            long id = ++nextId;
            scenarios.put(id, new SimulationScenario(id, studentId, baseId, null, version, name, type, description,
                    changesJson, null, ScenarioStatus.DRAFT, at, null));
            return id;
        }
        @Override public Optional<SimulationScenario> findScenario(long studentId, long id) {
            return Optional.ofNullable(scenarios.get(id)).filter(s -> s.studentId() == studentId);
        }
        @Override public List<SimulationScenario> findScenarios(long studentId) {
            return scenarios.values().stream().filter(s -> s.studentId() == studentId).toList();
        }
        private int set(long studentId, long id, ScenarioStatus status, String result, Long accepted, Instant at,
                        List<ScenarioStatus> from) {
            SimulationScenario s = findScenario(studentId, id).orElse(null);
            if (s == null || !from.contains(s.scenarioStatus())) return 0;
            scenarios.put(id, new SimulationScenario(id, studentId, s.baseScheduleId(), accepted, s.baseScheduleVersion(),
                    s.scenarioName(), s.scenarioType(), s.description(), s.changesJson(),
                    result == null ? s.resultSummaryJson() : result, status, s.createdAt(), at));
            return 1;
        }
        @Override public int markGenerated(long studentId, long id, String json) {
            return set(studentId, id, ScenarioStatus.GENERATED, json, null, null, List.of(ScenarioStatus.DRAFT, ScenarioStatus.GENERATED));
        }
        @Override public int markAccepted(long studentId, long id, long acceptedId, Instant at) {
            return set(studentId, id, ScenarioStatus.ACCEPTED, null, acceptedId, at, List.of(ScenarioStatus.GENERATED));
        }
        @Override public int markDiscarded(long studentId, long id) {
            return set(studentId, id, ScenarioStatus.DISCARDED, null, null, null, List.of(ScenarioStatus.DRAFT, ScenarioStatus.GENERATED));
        }
        @Override public List<SimulationSession> findSessions(long studentId, long scenarioId) {
            return simulationSessions.values().stream().filter(s -> s.studentId() == studentId && s.scenarioId() == scenarioId)
                    .sorted(Comparator.comparing(SimulationSession::proposedStart)).toList();
        }
        @Override public int deleteSessions(long studentId, long scenarioId) {
            List<SimulationSession> rows = findSessions(studentId, scenarioId);
            rows.forEach(s -> simulationSessions.remove(s.simulationSessionId()));
            return rows.size();
        }
        @Override public void insertSessions(long studentId, long scenarioId, List<NewSimulationSession> rows, Instant at) {
            for (NewSimulationSession r : rows) {
                long id = ++nextId;
                simulationSessions.put(id, new SimulationSession(id, studentId, scenarioId, r.sourceSessionId(), r.topicId(),
                        r.taskId(), r.recoveryItemId(), r.proposedStart(), r.proposedEnd(), r.changeReason(), at));
            }
        }
    };

    final TopicReader topicReader = new TopicReader() {
        @Override public List<Topic> findByStudentId(long studentId) {
            return topics.stream().filter(t -> t.studentId() == studentId).toList();
        }
        @Override public Optional<Topic> findById(long studentId, long topicId) {
            return findByStudentId(studentId).stream().filter(t -> t.topicId() == topicId).findFirst();
        }
        @Override public List<Topic> findBySubjectId(long studentId, long subjectId) {
            return findByStudentId(studentId).stream().filter(t -> t.subjectId() == subjectId).toList();
        }
    };

    final PrerequisiteReader prerequisiteReader = studentId -> edges.stream().filter(e -> e.studentId() == studentId).toList();

    final ProgressReader progressReader = new ProgressReader() {
        @Override public ProgressView getTopicProgress(long studentId, long topicId) { throw new UnsupportedOperationException(); }
        @Override public List<TopicProgress> findStoredByStudentId(long studentId) {
            return progress.stream().filter(p -> p.studentId() == studentId).toList();
        }
        @Override public List<TopicProgress> findStoredBySubjectId(long studentId, long subjectId) { return List.of(); }
    };

    final AcademicSnapshotLoader loader = new AcademicSnapshotLoader(topicReader, prerequisiteReader, progressReader,
            scheduleRepo, Optional.empty(), Optional.empty());
    final StudyAvailabilityService availabilityService = new StudyAvailabilityService(availabilityRepo, scheduleRepo, clock);
    final StudyScheduleService scheduleService = new StudyScheduleService(scheduleRepo, availabilityRepo, loader,
            new SchedulingEngine(), clock);
    final SimulationService simulationService = new SimulationService(simulationRepo, scheduleRepo, availabilityRepo,
            loader, new SchedulingEngine(), clock);

    /** Clears all fictional data so a cached Spring test context starts every test from the same state. */
    synchronized void reset() {
        schedules.clear(); sessions.clear(); availability.clear(); scenarios.clear(); simulationSessions.clear();
        topics.clear(); edges.clear(); progress.clear();
        nextId = 1000;
        now = NOW;
    }

    void topic(long studentId, long id, int minutes) {
        topics.add(new Topic(id, studentId, 1, "Topic " + id, null, minutes, NOW, NOW));
    }

    void edge(long studentId, long prerequisite, long dependent) {
        edges.add(new TopicPrerequisite(studentId, prerequisite, dependent, NOW));
    }

    long availability(long studentId, int dayOffset, int start, int end, boolean preferred) {
        long id = ++nextId;
        availability.put(id, new StudyAvailability(id, studentId, DAY.plusDays(dayOffset), start, end, preferred, NOW, NOW));
        return id;
    }

    static long minutes(StudySession s) {
        return Duration.between(s.startsAt(), s.endsAt()).toMinutes();
    }
}
