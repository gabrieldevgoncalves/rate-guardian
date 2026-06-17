package com.rateguardian.circuitbreaker;

import java.time.Duration;
import java.util.List;

import com.rateguardian.MutableClock;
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
class RedisCircuitBreakerTest {

    @Container
    static GenericContainer<?> redis = RedisTestSupport.redisContainer();

    CircuitBreakerRegistry registry;
    MutableClock clock;

    @BeforeEach
    void setUp() {
        StringRedisTemplate template = RedisTestSupport.template(redis);
        RedisTestSupport.flush(template);

        DefaultRedisScript<List> allow = new DefaultRedisScript<>();
        allow.setLocation(new ClassPathResource("scripts/cb_allow.lua"));
        allow.setResultType(List.class);

        DefaultRedisScript<Long> record = new DefaultRedisScript<>();
        record.setLocation(new ClassPathResource("scripts/cb_record.lua"));
        record.setResultType(Long.class);

        clock = MutableClock.startingNow();
        CircuitConfig config = new CircuitConfig(50.0, 4, 4, Duration.ofMillis(200), 2);
        registry = new CircuitBreakerRegistry(template, allow, record, config, "test",
                clock, event -> {
                }, new CircuitBreakerMetrics(new SimpleMeterRegistry()));
    }

    @Test
    void opensWhenFailureRateExceedsThreshold() {
        CircuitBreaker breaker = registry.breaker("svc");
        breaker.onSuccess();
        breaker.onSuccess();
        breaker.onFailure();
        breaker.onFailure();

        assertThat(breaker.state()).isEqualTo(CircuitState.OPEN);
        assertThat(breaker.tryAcquire()).isFalse();
    }

    @Test
    void recoversThroughHalfOpenToClosed() {
        CircuitBreaker breaker = registry.breaker("svc");
        breaker.onFailure();
        breaker.onFailure();
        breaker.onFailure();
        breaker.onFailure();
        assertThat(breaker.state()).isEqualTo(CircuitState.OPEN);

        clock.advance(Duration.ofMillis(250));

        assertThat(breaker.tryAcquire()).isTrue();
        assertThat(breaker.state()).isEqualTo(CircuitState.HALF_OPEN);
        breaker.onSuccess();
        breaker.onSuccess();

        assertThat(breaker.state()).isEqualTo(CircuitState.CLOSED);
    }

    @Test
    void halfOpenFailureReopens() {
        CircuitBreaker breaker = registry.breaker("svc");
        breaker.onFailure();
        breaker.onFailure();
        breaker.onFailure();
        breaker.onFailure();

        clock.advance(Duration.ofMillis(250));
        assertThat(breaker.tryAcquire()).isTrue();
        breaker.onFailure();

        assertThat(breaker.state()).isEqualTo(CircuitState.OPEN);
    }
}
