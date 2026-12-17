package com.fp.resilientrest.controller;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fp.resilientrest.model.ProductResponse;
import com.fp.resilientrest.model.Scenario;
import com.fp.resilientrest.exception.ProductNotFoundException;

@RestController
@RequestMapping("/internal")
@Profile("upstream")
public class UpstreamController {
    private final Duration slowDelay;
    private final Map<Scenario, AtomicInteger> attempts = new ConcurrentHashMap<>();

    public UpstreamController(@Value("${resilience-demo.provider.slow-delay:2s}") Duration slowDelay) {
        this.slowDelay = slowDelay;
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<?> getProduct(
            @PathVariable long id,
            @RequestParam(name = "scenario", defaultValue = "normal") String scenarioValue) {
        Scenario scenario = Scenario.from(scenarioValue);
        attempts.computeIfAbsent(scenario, ignored -> new AtomicInteger()).incrementAndGet();
        return switch (scenario) {
            case NORMAL -> ResponseEntity.ok(product(id));
            case UNAVAILABLE -> ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "simulated temporary unavailability"));
            case SLOW -> slowProduct(id);
            case MALFORMED -> ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("{not-valid-json");
        };
    }

    @GetMapping("/diagnostics/attempts")
    public Map<String, Integer> attemptCounts() {
        return attempts.entrySet().stream()
                .collect(java.util.stream.Collectors.toUnmodifiableMap(
                        entry -> entry.getKey().name().toLowerCase(),
                        entry -> entry.getValue().get()));
    }

    private ProductResponse product(long id) {
        if (id == 1) {
            return new ProductResponse(1, "Keyboard", 7999);
        }
        if (id == 2) {
            return new ProductResponse(2, "Mouse", 2999);
        }
        throw new ProductNotFoundException(id);
    }

    private ResponseEntity<?> slowProduct(long id) {
        try {
            Thread.sleep(slowDelay.toMillis());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "simulated slow response interrupted"));
        }
        return ResponseEntity.ok(product(id));
    }
}
