package com.fp.resilientrest.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.fp.resilientrest.client.ProductClient;
import com.fp.resilientrest.exception.UpstreamFailureException;
import com.fp.resilientrest.model.ProductResponse;
import com.fp.resilientrest.model.Scenario;
import com.fp.resilientrest.resilience.CircuitBreaker;
import com.fp.resilientrest.resilience.CircuitBreakerOpenException;

class ResilientProductServiceTest {
    @Test
    void retriesTransientFailureOnlyUpToConfiguredAttemptLimit() {
        AtomicInteger calls = new AtomicInteger();
        ProductClient client = (id, scenario) -> {
            calls.incrementAndGet();
            throw failure(true);
        };
        ResilientProductService service = service(client, 3);

        assertThrows(UpstreamFailureException.class,
                () -> service.findById(1, Scenario.NORMAL));

        assertEquals(3, calls.get());
    }

    @Test
    void doesNotRetryMalformedResponseAndCountsLogicalFailureForBreaker() {
        AtomicInteger calls = new AtomicInteger();
        ProductClient client = (id, scenario) -> {
            calls.incrementAndGet();
            throw failure(false);
        };
        CircuitBreaker breaker = new CircuitBreaker(2, Duration.ofSeconds(1));
        ResilientProductService service = new ResilientProductService(client, breaker, 4, Duration.ZERO);

        assertThrows(UpstreamFailureException.class,
                () -> service.findById(1, Scenario.MALFORMED));
        assertEquals(1, calls.get());

        assertThrows(UpstreamFailureException.class,
                () -> service.findById(1, Scenario.MALFORMED));
        assertEquals(2, calls.get());
        assertEquals(CircuitBreaker.State.OPEN, breaker.snapshot().state());
        assertThrows(CircuitBreakerOpenException.class,
                () -> service.findById(1, Scenario.NORMAL));
        assertEquals(2, calls.get());
    }

    private ResilientProductService service(ProductClient client, int maxAttempts) {
        return new ResilientProductService(
                client,
                new CircuitBreaker(10, Duration.ofSeconds(1)),
                maxAttempts,
                Duration.ZERO);
    }

    private UpstreamFailureException failure(boolean retryable) {
        return new UpstreamFailureException("simulated failure", retryable, false, null);
    }
}
