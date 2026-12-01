package com.studyroute.backend.features.whatifsimulator.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;

/** Single time source for the feature, replaceable in tests. Values are whole seconds (DATETIME precision). */
@Component
public class SimulatorClock {
    public Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }
}
