package com.rateguardian.annotation;

import com.rateguardian.ratelimit.RateLimitExceededException;
import com.rateguardian.ratelimit.RateLimitResult;
import com.rateguardian.ratelimit.RateLimiter;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.Ordered;

@Aspect
public class RateLimitAspect implements Ordered {

    private final RateLimiter rateLimiter;
    private final SpelKeyResolver keyResolver;

    public RateLimitAspect(RateLimiter rateLimiter, SpelKeyResolver keyResolver) {
        this.rateLimiter = rateLimiter;
        this.keyResolver = keyResolver;
    }

    @Around("@annotation(rateLimited)")
    public Object enforce(ProceedingJoinPoint joinPoint, RateLimited rateLimited) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String fallbackKey = signature.getDeclaringType().getSimpleName() + "#" + signature.getName();
        String key = keyResolver.resolve(rateLimited.key(), signature.getMethod(), joinPoint.getArgs(), fallbackKey);

        RateLimitResult result = rateLimiter.tryAcquire(key, rateLimited.limit(), rateLimited.windowMillis());
        if (!result.allowed()) {
            throw new RateLimitExceededException(key, result.retryAfterMillis());
        }
        return joinPoint.proceed();
    }

    @Override
    public int getOrder() {
        return 10;
    }
}
