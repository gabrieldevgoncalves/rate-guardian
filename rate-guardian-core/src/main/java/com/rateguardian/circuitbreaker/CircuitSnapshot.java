package com.rateguardian.circuitbreaker;

public record CircuitSnapshot(
        String name,
        CircuitState state,
        long calls,
        long failures,
        double failureRate,
        double failureRateThreshold,
        long openedAt) {
}
