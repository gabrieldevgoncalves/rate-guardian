package com.rateguardian.circuitbreaker;

public class CircuitOpenException extends RuntimeException {

    private final String circuit;

    public CircuitOpenException(String circuit) {
        super("Circuit '" + circuit + "' is OPEN");
        this.circuit = circuit;
    }

    public String circuit() {
        return circuit;
    }
}
