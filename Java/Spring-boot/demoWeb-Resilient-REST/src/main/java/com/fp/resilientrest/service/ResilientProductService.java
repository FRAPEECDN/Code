package com.fp.resilientrest.service;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import com.fp.resilientrest.client.ProductClient;
import com.fp.resilientrest.exception.ProductNotFoundException;
import com.fp.resilientrest.exception.UpstreamFailureException;
import com.fp.resilientrest.model.ProductResponse;
import com.fp.resilientrest.model.Scenario;
import com.fp.resilientrest.resilience.CircuitBreaker;

@Service
@Profile("gateway")
public class ResilientProductService {
    private static final Logger log = LoggerFactory.getLogger(ResilientProductService.class);

    private final ProductClient client;
    private final CircuitBreaker circuitBreaker;
    private final int maxAttempts;
    private final Duration retryBackoff;

    public ResilientProductService(
            ProductClient client,
            CircuitBreaker circuitBreaker,
            @Value("${resilience-demo.retry.max-attempts:2}") int maxAttempts,
            @Value("${resilience-demo.retry.backoff:100ms}") Duration retryBackoff) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("retry.max-attempts must be at least 1");
        }
        this.client = client;
        this.circuitBreaker = circuitBreaker;
        this.maxAttempts = maxAttempts;
        this.retryBackoff = retryBackoff;
    }

    public ProductResponse findById(long id, Scenario scenario) {
        circuitBreaker.acquirePermission();
        try {
            ProductResponse response = invokeWithRetry(id, scenario);
            circuitBreaker.recordSuccess();
            return response;
        } catch (ProductNotFoundException exception) {
            circuitBreaker.recordSuccess();
            throw exception;
        } catch (UpstreamFailureException exception) {
            circuitBreaker.recordFailure();
            throw exception;
        }
    }

    private ProductResponse invokeWithRetry(long id, Scenario scenario) {
        for (int attempt = 1; ; attempt++) {
            try {
                return client.findById(id, scenario);
            } catch (UpstreamFailureException exception) {
                if (!exception.isRetryable() || attempt >= maxAttempts) {
                    throw exception;
                }
                log.warn("Retrying safe GET for product {} after attempt {}: {}",
                        id, attempt, exception.getMessage());
                pauseBeforeRetry();
            }
        }
    }

    private void pauseBeforeRetry() {
        if (retryBackoff.isZero()) {
            return;
        }
        try {
            Thread.sleep(retryBackoff.toMillis());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new UpstreamFailureException(
                    "Interrupted while waiting to retry upstream request",
                    false,
                    false,
                    exception);
        }
    }
}
