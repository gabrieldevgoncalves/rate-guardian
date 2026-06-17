package com.rateguardian.circuitbreaker;

import java.time.Duration;

public record CircuitConfig(
        double failureRateThreshold,
        int slidingWindowSize,
        int minimumNumberOfCalls,
        Duration waitDurationInOpenState,
        int permittedCallsInHalfOpen) {

    public static CircuitConfig defaults() {
        return new CircuitConfig(50.0, 20, 10, Duration.ofSeconds(10), 3);
    }
}
