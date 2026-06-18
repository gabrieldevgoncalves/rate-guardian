package com.rateguardian.ratelimit;

import java.time.Clock;
import java.util.List;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

public class RedisSlidingWindowRateLimiter implements RateLimiter {

    private final StringRedisTemplate redis;
    private final RedisScript<List> script;
    private final RateLimiterMetrics metrics;
    private final String keyPrefix;
    private final Clock clock;

    public RedisSlidingWindowRateLimiter(StringRedisTemplate redis, RedisScript<List> script,
            RateLimiterMetrics metrics, String keyPrefix, Clock clock) {
        this.redis = redis;
        this.script = script;
        this.metrics = metrics;
        this.keyPrefix = keyPrefix;
        this.clock = clock;
    }

    @Override
    public RateLimitResult tryAcquire(String key, long limit, long windowMillis) {
        String redisKey = keyPrefix + ":rl:" + key;
        long now = clock.millis();
        List<?> result = redis.execute(script,
                List.of(redisKey, keyPrefix + ":metrics:allowed", keyPrefix + ":metrics:blocked",
                        keyPrefix + ":metrics:blocked-keys"),
                Long.toString(now), Long.toString(windowMillis), Long.toString(limit), key);

        if (result == null || result.size() < 3) {
            return new RateLimitResult(true, limit, 0L);
        }

        boolean allowed = ((Number) result.get(0)).longValue() == 1L;
        long remaining = ((Number) result.get(1)).longValue();
        long retryAfter = ((Number) result.get(2)).longValue();

        metrics.record(allowed);
        return new RateLimitResult(allowed, remaining, retryAfter);
    }
}
