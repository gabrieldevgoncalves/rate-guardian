package com.rateguardian.ratelimit;

import java.util.List;

public record RateLimitOverview(long allowed, long blocked, List<KeyCount> topBlocked) {
}
