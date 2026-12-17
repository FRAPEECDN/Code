package com.fp.resilientrest.resilience;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class CircuitBreakerTest {
    @Test
    void transitionsFromOpenThroughHalfOpenAndClosesAfterSuccess() {
        AtomicLong clock = new AtomicLong();
        CircuitBreaker breaker = new CircuitBreaker(1, Duration.ofSeconds(5), clock::get);
        breaker.acquirePermission();
        breaker.recordFailure();
        assertEquals(CircuitBreaker.State.OPEN, breaker.snapshot().state());
        assertThrows(CircuitBreakerOpenException.class, breaker::acquirePermission);

        clock.set(Duration.ofSeconds(5).toNanos());
        breaker.acquirePermission();
        assertEquals(CircuitBreaker.State.HALF_OPEN, breaker.snapshot().state());
        breaker.recordSuccess();

        assertEquals(CircuitBreaker.State.CLOSED, breaker.snapshot().state());
        assertEquals(0, breaker.snapshot().consecutiveFailures());
    }
}
