package com.fp.resilientrest.controller;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fp.resilientrest.model.ProductResponse;
import com.fp.resilientrest.model.Scenario;
import com.fp.resilientrest.resilience.CircuitBreaker;
import com.fp.resilientrest.service.ResilientProductService;

@RestController
@RequestMapping("/api")
@Profile("gateway")
public class GatewayController {
    private final ResilientProductService productService;
    private final CircuitBreaker circuitBreaker;

    public GatewayController(ResilientProductService productService, CircuitBreaker circuitBreaker) {
        this.productService = productService;
        this.circuitBreaker = circuitBreaker;
    }

    @GetMapping("/products/{id}")
    public ProductResponse getProduct(
            @PathVariable long id,
            @RequestParam(defaultValue = "normal") String scenario) {
        return productService.findById(id, Scenario.from(scenario));
    }

    @GetMapping("/resilience")
    public CircuitBreaker.Snapshot resilienceState() {
        return circuitBreaker.snapshot();
    }
}
