package com.fp.boot_demo_web.observability;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes a small HTTP operation that generates observable success and failure examples.
 */
@RestController
@RequestMapping("/api/observability")
public class ObservabilityController {
    private final TelemetryDemo telemetryDemo;

    /**
     * Creates the controller with the telemetry operation to expose over HTTP.
     *
     * @param telemetryDemo instrumented demo operation
     */
    public ObservabilityController(TelemetryDemo telemetryDemo) {
        this.telemetryDemo = telemetryDemo;
    }

    /**
     * Processes one supplied item, generating a trace, metrics, and a correlated log.
     *
     * @param item item identifier to process; provide a blank value to generate an error
     * @return the successful processing result
     */
    @GetMapping("/demo")
    public String runDemo(@RequestParam String item) {
        return telemetryDemo.process(item);
    }
}
