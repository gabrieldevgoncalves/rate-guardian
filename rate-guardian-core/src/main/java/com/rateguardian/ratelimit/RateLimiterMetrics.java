package com.rateguardian.ratelimit;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

public class RateLimiterMetrics {

    private final Counter allowed;
    private final Counter blocked;

    public RateLimiterMetrics(MeterRegistry meterRegistry) {
        this.allowed = Counter.builder("rate_guardian_rate_limit")
                .tag("result", "allowed").register(meterRegistry);
        this.blocked = Counter.builder("rate_guardian_rate_limit")
                .tag("result", "blocked").register(meterRegistry);
    }

    public void record(boolean wasAllowed) {
        if (wasAllowed) {
            allowed.increment();
            return;
        }
        blocked.increment();
    }
}
