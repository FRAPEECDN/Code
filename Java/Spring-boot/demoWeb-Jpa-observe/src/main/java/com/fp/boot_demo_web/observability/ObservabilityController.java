package com.fp.boot_demo_web.observability;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;

/**
 * Exposes a small HTTP operation that generates observable success and failure examples.
 */
@RestController
@RequestMapping("/api/observability")
public class ObservabilityController {
    private static final Logger log = LoggerFactory.getLogger(ObservabilityController.class);

    private final Optional<TelemetryDemo> telemetryDemo;
    private final ObjectProvider<ObservationRegistry> observationRegistry;

    /**
     * Creates the controller with the telemetry operation to expose over HTTP.
     *
     * @param telemetryDemo direct-SDK operation, when direct-SDK mode is active
     * @param observationRegistry Boot-managed observation registry
     */
    public ObservabilityController(
            Optional<TelemetryDemo> telemetryDemo,
            ObjectProvider<ObservationRegistry> observationRegistry) {
        this.telemetryDemo = telemetryDemo;
        this.observationRegistry = observationRegistry;
    }

    /**
     * Processes one supplied item, generating a trace, metrics, and a correlated log.
     *
     * @param item item identifier to process; provide a blank value to generate an error
     * @return the successful processing result
     */
    @GetMapping("/demo")
    public String runDemo(@RequestParam String item) {
        if (telemetryDemo.isPresent()) {
            return telemetryDemo.get().process(item);
        }

        ObservationRegistry registry = observationRegistry.getIfAvailable(
                ObservationRegistry::create);
        return Observation.createNotStarted("demo.process_item", registry)
                .lowCardinalityKeyValue("demo.mode", "boot-native")
                .observe(() -> {
                    if (item == null || item.isBlank()) {
                        log.error("Boot-native demo failed for an empty item");
                        throw new IllegalArgumentException("item must not be blank");
                    }
                    log.info("Boot-native demo processed item={}", item);
                    return "Processed " + item;
                });
    }
}
