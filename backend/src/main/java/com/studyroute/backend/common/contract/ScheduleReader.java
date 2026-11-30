package com.studyroute.backend.common.contract;

import com.studyroute.backend.common.model.StudySchedule;
import com.studyroute.backend.common.model.StudySession;
import java.util.List;
import java.util.Optional;

/** Read-only schedule access, e.g. for dashboard upcoming sessions. Writes stay with the simulator feature. */
public interface ScheduleReader {
    Optional<StudySchedule> findActive(long studentId);

    /** Sessions of an owned schedule ordered by start time; empty for a foreign or missing schedule. */
    List<StudySession> findSessions(long studentId, long scheduleId);
}
