package com.rateguardian.annotation;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import com.rateguardian.circuitbreaker.CircuitBreaker;
import com.rateguardian.circuitbreaker.CircuitBreakerRegistry;
import com.rateguardian.circuitbreaker.CircuitOpenException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.Ordered;

@Aspect
public class CircuitBreakerAspect implements Ordered {

    private final CircuitBreakerRegistry registry;

    public CircuitBreakerAspect(CircuitBreakerRegistry registry) {
        this.registry = registry;
    }

    @Around("@annotation(circuitProtected)")
    public Object enforce(ProceedingJoinPoint joinPoint, CircuitProtected circuitProtected) throws Throwable {
        CircuitBreaker breaker = registry.breaker(circuitProtected.name());
        if (!breaker.tryAcquire()) {
            return fallbackOrThrow(joinPoint, circuitProtected);
        }
        try {
            Object result = joinPoint.proceed();
            breaker.onSuccess();
            return result;
        } catch (Throwable ex) {
            breaker.onFailure();
            if (!circuitProtected.fallback().isBlank()) {
                return invokeFallback(joinPoint, circuitProtected.fallback());
            }
            throw ex;
        }
    }

    private Object fallbackOrThrow(ProceedingJoinPoint joinPoint, CircuitProtected circuitProtected) throws Throwable {
        if (!circuitProtected.fallback().isBlank()) {
            return invokeFallback(joinPoint, circuitProtected.fallback());
        }
        throw new CircuitOpenException(circuitProtected.name());
    }

    private Object invokeFallback(ProceedingJoinPoint joinPoint, String fallbackName) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Object target = joinPoint.getTarget();
        Method fallback;
        try {
            fallback = target.getClass().getMethod(fallbackName, signature.getMethod().getParameterTypes());
        } catch (NoSuchMethodException ex) {
            throw new IllegalStateException(
                    "Fallback method '" + fallbackName + "' not found on " + target.getClass().getSimpleName()
                    + " with parameters matching " + signature.getMethod().getName(), ex);
        }
        try {
            return fallback.invoke(target, joinPoint.getArgs());
        } catch (InvocationTargetException ex) {
            throw ex.getCause() == null ? ex : ex.getCause();
        }
    }

    @Override
    public int getOrder() {
        return 20;
    }
}
