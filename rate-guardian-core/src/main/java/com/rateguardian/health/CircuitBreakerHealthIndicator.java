package com.rateguardian.health;

import java.util.LinkedHashMap;
import java.util.Map;

import com.rateguardian.circuitbreaker.CircuitBreakerRegistry;
import com.rateguardian.circuitbreaker.CircuitSnapshot;
import com.rateguardian.circuitbreaker.CircuitState;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;

public class CircuitBreakerHealthIndicator implements HealthIndicator {

    private final CircuitBreakerRegistry registry;

    public CircuitBreakerHealthIndicator(CircuitBreakerRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Health health() {
        Map<String, Object> details = new LinkedHashMap<>();
        boolean anyOpen = false;
        for (CircuitSnapshot snapshot : registry.snapshots()) {
            details.put(snapshot.name(), snapshot.state());
            if (snapshot.state() == CircuitState.OPEN) {
                anyOpen = true;
            }
        }
        Health.Builder builder = anyOpen ? Health.down() : Health.up();
        return builder.withDetails(details).build();
    }
}
