package com.rateguardian.web;

import java.util.List;

import com.rateguardian.circuitbreaker.CircuitSnapshot;
import com.rateguardian.ratelimit.RateLimitOverview;

public record DashboardPayload(List<CircuitSnapshot> circuits, RateLimitOverview rateLimits, long timestamp) {
}
