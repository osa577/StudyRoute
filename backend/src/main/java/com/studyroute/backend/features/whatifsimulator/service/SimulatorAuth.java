package com.studyroute.backend.features.whatifsimulator.service;

/** Converts the Spring Security principal (the student ID set at login) into a trusted student ID. */
public final class SimulatorAuth {
    private SimulatorAuth() {}

    public static long studentId(Long principal) {
        return SchedulingSupport.requireStudent(principal);
    }
}
