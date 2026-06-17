package com.rateguardian.demo;

import com.rateguardian.annotation.CircuitProtected;
import org.springframework.stereotype.Service;

@Service
public class FlakyDownstream {

    private volatile boolean failing = false;

    public void setFailing(boolean failing) {
        this.failing = failing;
    }

    public boolean isFailing() {
        return failing;
    }

    @CircuitProtected(name = "downstream", fallback = "fallback")
    public String call() {
        if (failing) {
            throw new IllegalStateException("downstream failure");
        }
        return "downstream-ok";
    }

    public String fallback() {
        return "fallback-response";
    }
}
