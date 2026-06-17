package com.rateguardian.circuitbreaker;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

public class CircuitBreakerRegistry {

    private final Map<String, CircuitBreaker> breakers = new ConcurrentHashMap<>();
    private final StringRedisTemplate redis;
    private final RedisScript<List> allowScript;
    private final RedisScript<Long> recordScript;
    private final CircuitConfig defaultConfig;
    private final String keyPrefix;
    private final Clock clock;
    private final ApplicationEventPublisher events;
    private final CircuitBreakerMetrics metrics;

    public CircuitBreakerRegistry(StringRedisTemplate redis, RedisScript<List> allowScript,
            RedisScript<Long> recordScript, CircuitConfig defaultConfig, String keyPrefix,
            Clock clock, ApplicationEventPublisher events, CircuitBreakerMetrics metrics) {
        this.redis = redis;
        this.allowScript = allowScript;
        this.recordScript = recordScript;
        this.defaultConfig = defaultConfig;
        this.keyPrefix = keyPrefix;
        this.clock = clock;
        this.events = events;
        this.metrics = metrics;
    }

    public CircuitBreaker breaker(String name) {
        return breaker(name, defaultConfig);
    }

    public CircuitBreaker breaker(String name, CircuitConfig config) {
        return breakers.computeIfAbsent(name, key -> create(key, config));
    }

    private CircuitBreaker create(String name, CircuitConfig config) {
        redis.opsForSet().add(keyPrefix + ":circuits", name);
        CircuitBreaker breaker = new RedisCircuitBreaker(name, config, redis, allowScript, recordScript,
                keyPrefix, clock, events);
        metrics.register(name, breaker);
        return breaker;
    }

    public Set<String> names() {
        Set<String> members = redis.opsForSet().members(keyPrefix + ":circuits");
        return members == null ? Set.of() : members;
    }

    public List<CircuitSnapshot> snapshots() {
        return names().stream()
                .map(this::snapshot)
                .sorted(Comparator.comparing(CircuitSnapshot::name))
                .toList();
    }

    public CircuitSnapshot snapshot(String name) {
        String stateKey = keyPrefix + ":cb:" + name;
        List<Object> fields = redis.opsForHash().multiGet(stateKey, List.of("state", "openedAt", "failures"));
        CircuitState state = fields.get(0) == null ? CircuitState.CLOSED : CircuitState.valueOf(fields.get(0).toString());
        long openedAt = fields.get(1) == null ? 0L : Long.parseLong(fields.get(1).toString());
        long failures = fields.get(2) == null ? 0L : Long.parseLong(fields.get(2).toString());

        Long size = redis.opsForList().size(stateKey + ":win");
        long calls = size == null ? 0L : size;
        double failureRate = calls == 0L ? 0.0 : (failures * 100.0) / calls;

        CircuitBreaker breaker = breakers.get(name);
        double threshold = breaker == null ? defaultConfig.failureRateThreshold() : breaker.config().failureRateThreshold();

        return new CircuitSnapshot(name, state, calls, failures, failureRate, threshold, openedAt);
    }
}
