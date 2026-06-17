package com.rateguardian.ratelimit;

public interface RateLimiter {

    RateLimitResult tryAcquire(String key, long limit, long windowMillis);
}
