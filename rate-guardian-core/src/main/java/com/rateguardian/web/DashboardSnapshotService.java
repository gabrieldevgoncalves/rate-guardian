package com.rateguardian.web;

import com.rateguardian.circuitbreaker.CircuitBreakerRegistry;
import com.rateguardian.ratelimit.RateLimitMetricsReader;

public class DashboardSnapshotService {

    private final CircuitBreakerRegistry registry;
    private final RateLimitMetricsReader rateLimits;

    public DashboardSnapshotService(CircuitBreakerRegistry registry, RateLimitMetricsReader rateLimits) {
        this.registry = registry;
        this.rateLimits = rateLimits;
    }

    public DashboardPayload current() {
        return new DashboardPayload(registry.snapshots(), rateLimits.overview(), System.currentTimeMillis());
    }
}
