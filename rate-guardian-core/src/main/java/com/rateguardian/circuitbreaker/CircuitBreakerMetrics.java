package com.rateguardian.circuitbreaker;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;

public class CircuitBreakerMetrics {

    private final MeterRegistry registry;

    public CircuitBreakerMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public void register(String name, CircuitBreaker breaker) {
        Gauge.builder("rate_guardian_circuit_state", breaker, b -> b.state().ordinal())
                .tag("circuit", name)
                .register(registry);
    }
}
