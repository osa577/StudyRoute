package com.studyroute.backend.features.whatifsimulator.service;

import com.studyroute.backend.features.whatifsimulator.algorithm.SchedulingEngine;
import com.studyroute.backend.features.whatifsimulator.algorithm.SchedulingOperations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers the framework-free scheduling algorithm as a Spring bean. */
@Configuration(proxyBeanMethods = false)
public class SimulatorConfig {
    @Bean
    public SchedulingOperations simulatorSchedulingEngine() {
        return new SchedulingEngine();
    }
}
