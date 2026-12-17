package com.fp.resilientrest.resilience;

public class CircuitBreakerOpenException extends RuntimeException {
    public CircuitBreakerOpenException() {
        super("Upstream circuit is open; request was not sent");
    }
}
