package com.rateguardian.config;

import java.time.Duration;
import java.util.List;

import com.rateguardian.circuitbreaker.CircuitConfig;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("rate-guardian")
public class RateGuardianProperties {

    private String keyPrefix = "rate-guardian";
    private final Dashboard dashboard = new Dashboard();
    private final CircuitBreaker circuitBreaker = new CircuitBreaker();

    public String getKeyPrefix() {
        return keyPrefix;
    }

    public void setKeyPrefix(String keyPrefix) {
        if (keyPrefix == null || keyPrefix.isBlank()) {
            throw new IllegalArgumentException("rate-guardian.key-prefix must not be blank");
        }
        this.keyPrefix = keyPrefix;
    }

    public Dashboard getDashboard() {
        return dashboard;
    }

    public CircuitBreaker getCircuitBreaker() {
        return circuitBreaker;
    }

    public static class Dashboard {

        private boolean enabled = true;
        private String basePath = "/rate-guardian/api";
        private long snapshotIntervalMs = 1000L;
        private List<String> allowedOrigins = List.of("http://localhost:3000");

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getBasePath() {
            return basePath;
        }

        public void setBasePath(String basePath) {
            this.basePath = basePath;
        }

        public long getSnapshotIntervalMs() {
            return snapshotIntervalMs;
        }

        public void setSnapshotIntervalMs(long snapshotIntervalMs) {
            this.snapshotIntervalMs = snapshotIntervalMs;
        }

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }

    public static class CircuitBreaker {

        private double failureRateThreshold = 50.0;
        private int slidingWindowSize = 20;
        private int minimumNumberOfCalls = 10;
        private Duration waitDurationInOpenState = Duration.ofSeconds(10);
        private int permittedCallsInHalfOpen = 3;

        public CircuitConfig toConfig() {
            return new CircuitConfig(failureRateThreshold, slidingWindowSize, minimumNumberOfCalls,
                    waitDurationInOpenState, permittedCallsInHalfOpen);
        }

        public double getFailureRateThreshold() {
            return failureRateThreshold;
        }

        public void setFailureRateThreshold(double failureRateThreshold) {
            if (failureRateThreshold <= 0 || failureRateThreshold > 100) {
                throw new IllegalArgumentException("rate-guardian.circuit-breaker.failure-rate-threshold must be in (0, 100]");
            }
            this.failureRateThreshold = failureRateThreshold;
        }

        public int getSlidingWindowSize() {
            return slidingWindowSize;
        }

        public void setSlidingWindowSize(int slidingWindowSize) {
            if (slidingWindowSize < 2) {
                throw new IllegalArgumentException("rate-guardian.circuit-breaker.sliding-window-size must be >= 2");
            }
            this.slidingWindowSize = slidingWindowSize;
        }

        public int getMinimumNumberOfCalls() {
            return minimumNumberOfCalls;
        }

        public void setMinimumNumberOfCalls(int minimumNumberOfCalls) {
            if (minimumNumberOfCalls < 1) {
                throw new IllegalArgumentException("rate-guardian.circuit-breaker.minimum-number-of-calls must be >= 1");
            }
            this.minimumNumberOfCalls = minimumNumberOfCalls;
        }

        public Duration getWaitDurationInOpenState() {
            return waitDurationInOpenState;
        }

        public void setWaitDurationInOpenState(Duration waitDurationInOpenState) {
            this.waitDurationInOpenState = waitDurationInOpenState;
        }

        public int getPermittedCallsInHalfOpen() {
            return permittedCallsInHalfOpen;
        }

        public void setPermittedCallsInHalfOpen(int permittedCallsInHalfOpen) {
            this.permittedCallsInHalfOpen = permittedCallsInHalfOpen;
        }
    }
}
