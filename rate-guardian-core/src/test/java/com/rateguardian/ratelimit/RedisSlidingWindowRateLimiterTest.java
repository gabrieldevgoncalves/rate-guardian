package com.rateguardian.ratelimit;

import java.time.Clock;
import java.util.List;

import com.rateguardian.RedisTestSupport;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class RedisSlidingWindowRateLimiterTest {

    @Container
    static GenericContainer<?> redis = RedisTestSupport.redisContainer();

    StringRedisTemplate template;
    RateLimiter limiter;

    @BeforeEach
    void setUp() {
        template = RedisTestSupport.template(redis);
        RedisTestSupport.flush(template);

        DefaultRedisScript<List> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("scripts/sliding_window.lua"));
        script.setResultType(List.class);

        RateLimiterMetrics metrics = new RateLimiterMetrics(new SimpleMeterRegistry());
        limiter = new RedisSlidingWindowRateLimiter(template, script, metrics, "test", Clock.systemUTC());
    }

    @Test
    void allowsUpToLimitThenBlocks() {
        for (int i = 0; i < 5; i++) {
            assertThat(limiter.tryAcquire("user-1", 5, 60_000).allowed()).isTrue();
        }
        RateLimitResult blocked = limiter.tryAcquire("user-1", 5, 60_000);
        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.retryAfterMillis()).isPositive();
    }

    @Test
    void tracksRemainingBudget() {
        RateLimitResult first = limiter.tryAcquire("user-2", 3, 60_000);
        assertThat(first.allowed()).isTrue();
        assertThat(first.remaining()).isEqualTo(2);
    }

    @Test
    void keysAreIsolated() {
        for (int i = 0; i < 5; i++) {
            limiter.tryAcquire("a", 5, 60_000);
        }
        assertThat(limiter.tryAcquire("a", 5, 60_000).allowed()).isFalse();
        assertThat(limiter.tryAcquire("b", 5, 60_000).allowed()).isTrue();
    }
}
