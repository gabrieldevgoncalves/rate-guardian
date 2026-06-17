package com.rateguardian.circuitbreaker;

public enum CircuitState {

    CLOSED,
    OPEN,
    HALF_OPEN;

    public static CircuitState fromCode(long code) {
        return switch ((int) code) {
            case 1 -> OPEN;
            case 2 -> HALF_OPEN;
            default -> CLOSED;
        };
    }
}
