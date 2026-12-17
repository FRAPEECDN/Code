package com.fp.boot_demo_web.observability;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Creates and manages the OpenTelemetry runtime for the Spring application.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(
        name = "observability.mode",
        havingValue = "direct-sdk",
        matchIfMissing = true)
public class TelemetryConfiguration {
    /**
     * Creates the telemetry configuration.
     */
    public TelemetryConfiguration() {
    }

    /**
     * Creates the default OTLP runtime unless the application supplies another runtime.
     *
     * @param serviceName value for the telemetry {@code service.name} resource attribute
     * @param endpoint OTLP/HTTP collector base URL
     * @return an SDK runtime closed automatically with the Spring context
     */
    @Bean
    @ConditionalOnMissingBean(TelemetryRuntime.class)
    TelemetryRuntime telemetryRuntime(
            @Value("${observability.service-name:${spring.application.name:demoWeb-Jpa-observe}}") String serviceName,
            @Value("${observability.otlp.endpoint:http://localhost:4318}") String endpoint) {
        return TelemetryRuntime.connect(serviceName, endpoint);
    }

    /**
     * Creates the application component that records the custom telemetry example.
     *
     * @param runtime application-owned OpenTelemetry SDK runtime
     * @return the telemetry demonstration service
     */
    @Bean
    TelemetryDemo telemetryDemo(TelemetryRuntime runtime) {
        return new TelemetryDemo(runtime.openTelemetry());
    }
}
