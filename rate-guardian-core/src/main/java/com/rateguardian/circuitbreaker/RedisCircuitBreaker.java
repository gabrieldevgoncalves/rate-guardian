package com.rateguardian.circuitbreaker;

import java.time.Clock;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

public class RedisCircuitBreaker implements CircuitBreaker {

    private final String name;
    private final CircuitConfig config;
    private final StringRedisTemplate redis;
    private final RedisScript<List> allowScript;
    private final RedisScript<Long> recordScript;
    private final String stateKey;
    private final String winKey;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    private volatile CircuitState lastState;

    public RedisCircuitBreaker(String name, CircuitConfig config, StringRedisTemplate redis,
            RedisScript<List> allowScript, RedisScript<Long> recordScript, String keyPrefix,
            Clock clock, ApplicationEventPublisher events) {
        this.name = name;
        this.config = config;
        this.redis = redis;
        this.allowScript = allowScript;
        this.recordScript = recordScript;
        this.stateKey = keyPrefix + ":cb:" + name;
        this.winKey = this.stateKey + ":win";
        this.clock = clock;
        this.events = events;
        this.lastState = readState();
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public CircuitConfig config() {
        return config;
    }

    @Override
    public boolean tryAcquire() {
        List<?> result = redis.execute(allowScript, List.of(stateKey),
                Long.toString(clock.millis()),
                Long.toString(config.waitDurationInOpenState().toMillis()),
                Integer.toString(config.permittedCallsInHalfOpen()));
        if (result == null || result.size() < 2) {
            return true;
        }
        boolean allowed = ((Number) result.get(0)).longValue() == 1L;
        transitionTo(CircuitState.fromCode(((Number) result.get(1)).longValue()));
        return allowed;
    }

    @Override
    public void onSuccess() {
        record("0");
    }

    @Override
    public void onFailure() {
        record("1");
    }

    private void record(String outcome) {
        Long code = redis.execute(recordScript, List.of(stateKey, winKey),
                outcome,
                Integer.toString(config.slidingWindowSize()),
                Double.toString(config.failureRateThreshold()),
                Integer.toString(config.minimumNumberOfCalls()),
                Integer.toString(config.permittedCallsInHalfOpen()),
                Long.toString(clock.millis()));
        if (code != null) {
            transitionTo(CircuitState.fromCode(code));
        }
    }

    @Override
    public CircuitState state() {
        CircuitState current = readState();
        lastState = current;
        return current;
    }

    private CircuitState readState() {
        Object value = redis.opsForHash().get(stateKey, "state");
        return value == null ? CircuitState.CLOSED : CircuitState.valueOf(value.toString());
    }

    private void transitionTo(CircuitState newState) {
        CircuitState previous = lastState;
        if (previous != newState) {
            lastState = newState;
            events.publishEvent(new CircuitStateChangedEvent(name, previous, newState, clock.instant()));
        }
    }
}
