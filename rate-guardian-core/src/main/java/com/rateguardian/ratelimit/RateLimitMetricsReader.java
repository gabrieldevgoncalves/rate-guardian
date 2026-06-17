package com.rateguardian.ratelimit;

import java.util.List;
import java.util.Set;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;

public class RateLimitMetricsReader {

    private final StringRedisTemplate redis;
    private final String keyPrefix;

    public RateLimitMetricsReader(StringRedisTemplate redis, String keyPrefix) {
        this.redis = redis;
        this.keyPrefix = keyPrefix;
    }

    public RateLimitOverview overview() {
        long allowed = parse(redis.opsForValue().get(keyPrefix + ":metrics:allowed"));
        long blocked = parse(redis.opsForValue().get(keyPrefix + ":metrics:blocked"));
        Set<ZSetOperations.TypedTuple<String>> top =
                redis.opsForZSet().reverseRangeWithScores(keyPrefix + ":metrics:blocked-keys", 0, 9);
        List<KeyCount> topBlocked = top == null ? List.of() : top.stream()
                .map(tuple -> new KeyCount(tuple.getValue(), score(tuple)))
                .toList();
        return new RateLimitOverview(allowed, blocked, topBlocked);
    }

    private static long parse(String value) {
        return value == null ? 0L : Long.parseLong(value);
    }

    private static long score(ZSetOperations.TypedTuple<String> tuple) {
        return tuple.getScore() == null ? 0L : tuple.getScore().longValue();
    }
}
