package com.rateguardian.circuitbreaker;

import java.util.function.Supplier;

public interface CircuitBreaker {

    String name();

    CircuitConfig config();

    boolean tryAcquire();

    void onSuccess();

    void onFailure();

    CircuitState state();

    default <T> T execute(Supplier<T> action) {
        if (!tryAcquire()) {
            throw new CircuitOpenException(name());
        }
        try {
            T result = action.get();
            onSuccess();
            return result;
        } catch (RuntimeException ex) {
            onFailure();
            throw ex;
        }
    }
}
