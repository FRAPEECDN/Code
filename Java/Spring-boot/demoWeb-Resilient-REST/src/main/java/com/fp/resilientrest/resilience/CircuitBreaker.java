package com.fp.resilientrest.resilience;

import java.time.Duration;
import java.util.function.LongSupplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * An in-process breaker for gateway requests. It counts one exhausted lookup
 * as one failure, regardless of how many HTTP attempts the retry policy made.
 * Synchronization protects the state and permits only one half-open probe.
 */
@Component
@Profile("gateway")
public class CircuitBreaker {
    private final int failureThreshold;
    private final long openDurationNanos;
    private final LongSupplier nanoTime;

    private State state = State.CLOSED;
    private int consecutiveFailures;
    private long openedAtNanos;
    private boolean halfOpenRequestInFlight;

    @Autowired
    public CircuitBreaker(
            @Value("${resilience-demo.circuit-breaker.failure-threshold:2}") int failureThreshold,
            @Value("${resilience-demo.circuit-breaker.open-duration:15s}") Duration openDuration) {
        this(failureThreshold, openDuration, System::nanoTime);
    }

    CircuitBreaker(int failureThreshold, Duration openDuration, LongSupplier nanoTime) {
        if (failureThreshold < 1) {
            throw new IllegalArgumentException("failure-threshold must be at least 1");
        }
        if (openDuration.isNegative() || openDuration.isZero()) {
            throw new IllegalArgumentException("open-duration must be positive");
        }
        this.failureThreshold = failureThreshold;
        this.openDurationNanos = openDuration.toNanos();
        // A monotonic, injectable clock avoids wall-clock jumps and makes cooldown tests deterministic.
        this.nanoTime = nanoTime;
    }

    /**
     * Rejects calls while open and reserves the sole probe after the cooldown.
     */
    public synchronized void acquirePermission() {
        if (state == State.OPEN) {
            if (nanoTime.getAsLong() - openedAtNanos < openDurationNanos) {
                throw new CircuitBreakerOpenException();
            }
            state = State.HALF_OPEN;
        }

        if (state == State.HALF_OPEN) {
            if (halfOpenRequestInFlight) {
                throw new CircuitBreakerOpenException();
            }
            halfOpenRequestInFlight = true;
        }
    }

    /** Closes the breaker and clears the consecutive-failure count. */
    public synchronized void recordSuccess() {
        state = State.CLOSED;
        consecutiveFailures = 0;
        halfOpenRequestInFlight = false;
    }

    /** Opens the breaker at the threshold, or immediately after a failed probe. */
    public synchronized void recordFailure() {
        halfOpenRequestInFlight = false;
        if (state == State.HALF_OPEN || ++consecutiveFailures >= failureThreshold) {
            state = State.OPEN;
            openedAtNanos = nanoTime.getAsLong();
        }
    }

    public synchronized Snapshot snapshot() {
        return new Snapshot(state, consecutiveFailures, failureThreshold, openDurationNanos);
    }

    public enum State {
        CLOSED,
        OPEN,
        HALF_OPEN
    }

    public record Snapshot(State state, int consecutiveFailures, int failureThreshold, long openDurationNanos) {
        public long openDurationMillis() {
            return Duration.ofNanos(openDurationNanos).toMillis();
        }
    }
}
