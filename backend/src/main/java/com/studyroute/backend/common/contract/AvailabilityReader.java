package com.studyroute.backend.common.contract;

import com.studyroute.backend.common.model.StudyAvailability;
import java.time.LocalDate;
import java.util.List;

/** Read-only availability access for other features. Writes go through the simulator's availability service. */
public interface AvailabilityReader {
    /** Owned periods with available_date in [from, to], ordered by date and start minute. */
    List<StudyAvailability> findByDateRange(long studentId, LocalDate from, LocalDate to);
}
