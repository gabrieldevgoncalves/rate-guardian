package com.rateguardian.config;

import java.time.Clock;
import java.util.List;

import com.rateguardian.annotation.CircuitBreakerAspect;
import com.rateguardian.annotation.RateLimitAspect;
import com.rateguardian.annotation.SpelKeyResolver;
import com.rateguardian.circuitbreaker.CircuitBreakerMetrics;
import com.rateguardian.circuitbreaker.CircuitBreakerRegistry;
import com.rateguardian.health.CircuitBreakerHealthIndicator;
import com.rateguardian.ratelimit.RateLimitMetricsReader;
import com.rateguardian.ratelimit.RateLimiter;
import com.rateguardian.ratelimit.RateLimiterMetrics;
import com.rateguardian.ratelimit.RedisSlidingWindowRateLimiter;
import com.rateguardian.web.DashboardController;
import com.rateguardian.web.DashboardSnapshotService;
import com.rateguardian.web.GuardianExceptionHandler;
import com.rateguardian.web.SseEmitterRegistry;
import com.rateguardian.web.StreamController;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@AutoConfiguration
@ConditionalOnClass(StringRedisTemplate.class)
@EnableConfigurationProperties(RateGuardianProperties.class)
public class RateGuardianAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public Clock rateGuardianClock() {
        return Clock.systemUTC();
    }

    @Bean
    @Qualifier("slidingWindowScript")
    public RedisScript<List> slidingWindowScript() {
        return script("scripts/sliding_window.lua", List.class);
    }

    @Bean
    @Qualifier("circuitAllowScript")
    public RedisScript<List> circuitAllowScript() {
        return script("scripts/cb_allow.lua", List.class);
    }

    @Bean
    @Qualifier("circuitRecordScript")
    public RedisScript<Long> circuitRecordScript() {
        return script("scripts/cb_record.lua", Long.class);
    }

    @Bean
    public RateLimiterMetrics rateLimiterMetrics(MeterRegistry meterRegistry) {
        return new RateLimiterMetrics(meterRegistry);
    }

    @Bean
    public RateLimiter rateLimiter(StringRedisTemplate redis,
            @Qualifier("slidingWindowScript") RedisScript<List> slidingWindowScript,
            RateLimiterMetrics metrics, RateGuardianProperties properties, Clock clock) {
        return new RedisSlidingWindowRateLimiter(redis, slidingWindowScript, metrics,
                properties.getKeyPrefix(), clock);
    }

    @Bean
    public RateLimitMetricsReader rateLimitMetricsReader(StringRedisTemplate redis,
            RateGuardianProperties properties) {
        return new RateLimitMetricsReader(redis, properties.getKeyPrefix());
    }

    @Bean
    public CircuitBreakerMetrics circuitBreakerMetrics(MeterRegistry meterRegistry) {
        return new CircuitBreakerMetrics(meterRegistry);
    }

    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry(StringRedisTemplate redis,
            @Qualifier("circuitAllowScript") RedisScript<List> circuitAllowScript,
            @Qualifier("circuitRecordScript") RedisScript<Long> circuitRecordScript,
            RateGuardianProperties properties, Clock clock, ApplicationEventPublisher events,
            CircuitBreakerMetrics metrics) {
        return new CircuitBreakerRegistry(redis, circuitAllowScript, circuitRecordScript,
                properties.getCircuitBreaker().toConfig(), properties.getKeyPrefix(), clock, events, metrics);
    }

    @Bean
    @ConditionalOnMissingBean
    public SpelKeyResolver spelKeyResolver() {
        return new SpelKeyResolver();
    }

    @Bean
    public RateLimitAspect rateLimitAspect(RateLimiter rateLimiter, SpelKeyResolver keyResolver) {
        return new RateLimitAspect(rateLimiter, keyResolver);
    }

    @Bean
    public CircuitBreakerAspect circuitBreakerAspect(CircuitBreakerRegistry registry) {
        return new CircuitBreakerAspect(registry);
    }

    @Bean
    public GuardianExceptionHandler guardianExceptionHandler() {
        return new GuardianExceptionHandler();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static <T> RedisScript<T> script(String location, Class<?> resultType) {
        DefaultRedisScript script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource(location));
        script.setResultType(resultType);
        return script;
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(HealthIndicator.class)
    public static class HealthConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public CircuitBreakerHealthIndicator circuitBreakerHealthIndicator(CircuitBreakerRegistry registry) {
            return new CircuitBreakerHealthIndicator(registry);
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableScheduling
    @ConditionalOnProperty(prefix = "rate-guardian.dashboard", name = "enabled",
            havingValue = "true", matchIfMissing = true)
    public static class DashboardConfiguration {

        @Bean
        public DashboardSnapshotService dashboardSnapshotService(CircuitBreakerRegistry registry,
                RateLimitMetricsReader reader) {
            return new DashboardSnapshotService(registry, reader);
        }

        @Bean
        public SseEmitterRegistry sseEmitterRegistry(DashboardSnapshotService snapshots) {
            return new SseEmitterRegistry(snapshots);
        }

        @Bean
        public DashboardController dashboardController(DashboardSnapshotService snapshots) {
            return new DashboardController(snapshots);
        }

        @Bean
        public StreamController streamController(SseEmitterRegistry emitters) {
            return new StreamController(emitters);
        }

        @Bean
        public WebMvcConfigurer rateGuardianCorsConfigurer(RateGuardianProperties properties) {
            return new WebMvcConfigurer() {
                @Override
                public void addCorsMappings(CorsRegistry registry) {
                    registry.addMapping(properties.getDashboard().getBasePath() + "/**")
                            .allowedOrigins(properties.getDashboard().getAllowedOrigins().toArray(new String[0]))
                            .allowedMethods("GET");
                }
            };
        }
    }
}
