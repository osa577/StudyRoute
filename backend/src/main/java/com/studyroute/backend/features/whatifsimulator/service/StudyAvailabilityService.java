package com.studyroute.backend.features.whatifsimulator.service;

import static com.studyroute.backend.features.whatifsimulator.service.SchedulingSupport.*;

import com.studyroute.backend.common.model.StudyAvailability;
import com.studyroute.backend.features.whatifsimulator.algorithm.AvailabilityPeriod;
import com.studyroute.backend.features.whatifsimulator.algorithm.AvailabilityProcessor;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.AvailabilityRequest;
import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.AvailabilityView;
import com.studyroute.backend.features.whatifsimulator.repository.StudyAvailabilityRepository;
import com.studyroute.backend.features.whatifsimulator.repository.StudyScheduleRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Study availability management (FR-022 to FR-024). Overlaps are rejected; adjacent periods are allowed. */
@Service
public class StudyAvailabilityService {
    static final int MAX_RANGE_DAYS = 366;
    private final StudyAvailabilityRepository availability;
    private final StudyScheduleRepository schedules;
    private final SimulatorClock clock;

    public StudyAvailabilityService(StudyAvailabilityRepository availability, StudyScheduleRepository schedules,
                                    SimulatorClock clock) {
        this.availability = availability;
        this.schedules = schedules;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<AvailabilityView> list(long studentId, LocalDate from, LocalDate to) {
        List<StudyAvailability> rows;
        if (from == null && to == null) {
            rows = availability.findAll(studentId);
        } else {
            if (from == null || to == null) throw SimulatorException.invalid(from == null ? "from" : "to", "Provide both from and to");
            if (to.isBefore(from)) throw SimulatorException.invalid("to", "Must not be before from");
            if (ChronoUnit.DAYS.between(from, to) >= MAX_RANGE_DAYS) throw SimulatorException.invalid("to", "Range must not exceed 366 days");
            rows = availability.findByDateRange(studentId, from, to);
        }
        List<AvailabilityView> result = new ArrayList<>(rows.size());
        for (StudyAvailability row : rows) result.add(view(row));
        return result;
    }

    @Transactional(readOnly = true)
    public AvailabilityView get(long studentId, long availabilityId) {
        return view(availability.findById(studentId, availabilityId).orElseThrow(SimulatorException::notFound));
    }

    @Transactional
    public AvailabilityView create(long studentId, AvailabilityRequest request) {
        AvailabilityPeriod period = validate(request);
        if (!schedules.lockStudent(studentId)) throw SimulatorException.notFound();
        requireNotPast(studentId, period.date());
        requireNoOverlap(studentId, period, 0);
        long id = availability.insert(studentId, period.date(), period.startMinute(), period.endMinute(),
                period.preferred(), clock.now());
        return get(studentId, id);
    }

    @Transactional
    public AvailabilityView update(long studentId, long availabilityId, AvailabilityRequest request) {
        AvailabilityPeriod period = validate(request);
        if (!schedules.lockStudent(studentId)) throw SimulatorException.notFound();
        StudyAvailability existing = availability.findById(studentId, availabilityId).orElseThrow(SimulatorException::notFound);
        requireNotPast(studentId, existing.availableDate());
        requireNotPast(studentId, period.date());
        requireNoOverlap(studentId, period, availabilityId);
        availability.update(studentId, availabilityId, period.date(), period.startMinute(), period.endMinute(),
                period.preferred(), clock.now());
        return get(studentId, availabilityId);
    }

    @Transactional
    public void delete(long studentId, long availabilityId) {
        if (!schedules.lockStudent(studentId)) throw SimulatorException.notFound();
        if (availability.delete(studentId, availabilityId) == 0) throw SimulatorException.notFound();
    }

    static AvailabilityPeriod validate(AvailabilityRequest request) {
        if (request == null) throw SimulatorException.invalid("body", "Request body is required");
        if (request.availableDate() == null) throw SimulatorException.invalid("availableDate", "Date is required");
        if (request.startMinute() == null || request.startMinute() < 0 || request.startMinute() > 1439) {
            throw SimulatorException.invalid("startMinute", "Must be between 0 and 1439");
        }
        if (request.endMinute() == null || request.endMinute() < 1 || request.endMinute() > 1440) {
            throw SimulatorException.invalid("endMinute", "Must be between 1 and 1440");
        }
        if (request.startMinute() >= request.endMinute()) {
            throw SimulatorException.invalid("endMinute", "End must be after start; split periods that cross midnight");
        }
        return new AvailabilityPeriod(request.availableDate(), request.startMinute(), request.endMinute(),
                Boolean.TRUE.equals(request.preferred()));
    }

    private void requireNotPast(long studentId, LocalDate date) {
        LocalDate today = LocalDate.ofInstant(clock.now(), zone(schedules.findTimezone(studentId).orElse(null)));
        if (date.isBefore(today)) throw SimulatorException.invalid("availableDate", "Past dates cannot be changed");
    }

    private void requireNoOverlap(long studentId, AvailabilityPeriod period, long ignoreId) {
        List<AvailabilityPeriod> sameDay = new ArrayList<>();
        for (StudyAvailability row : availability.findByDate(studentId, period.date())) {
            if (row.availabilityId() != ignoreId) sameDay.add(SchedulingSupport.period(row));
        }
        sameDay.add(period);
        AvailabilityProcessor.findOverlap(sameDay).ifPresent(message -> {
            throw new SimulatorException("AVAILABILITY_CONFLICT", message);
        });
    }

    static AvailabilityView view(StudyAvailability a) {
        return new AvailabilityView(a.availabilityId(), a.availableDate(), a.startMinute(), a.endMinute(),
                a.preferred(), a.availableMinutes());
    }
}
