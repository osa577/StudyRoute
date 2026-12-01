package com.studyroute.backend.features.debtdetector.model;

/**
 * Recovery priority categories derived
 * from the Binary Min-Heap priority key.
 */
public enum PriorityCategory {

    CRITICAL,
    HIGH,
    MEDIUM,
    LOW;

    public static PriorityCategory fromKey(
            int priorityKey) {

        if (priorityKey < 0 || priorityKey > 1000) {
            throw new IllegalArgumentException(
                    "Priority key must be between 0 and 1000");
        }

        if (priorityKey < 250) {
            return CRITICAL;
        }

        if (priorityKey < 500) {
            return HIGH;
        }

        if (priorityKey < 750) {
            return MEDIUM;
        }

        return LOW;
    }
}