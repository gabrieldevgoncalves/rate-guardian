package com.rateguardian.circuitbreaker;

import java.time.Instant;

public record CircuitStateChangedEvent(String circuit, CircuitState from, CircuitState to, Instant at) {
}
