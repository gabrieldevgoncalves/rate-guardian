package com.rateguardian.ratelimit;

public record RateLimitResult(boolean allowed, long remaining, long retryAfterMillis) {
}
