package com.fp.boot_demo_web.observability;

import java.time.Duration;
import java.util.Objects;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.exporter.otlp.http.logs.OtlpHttpLogRecordExporter;
import io.opentelemetry.exporter.otlp.http.metrics.OtlpHttpMetricExporter;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.logs.export.BatchLogRecordProcessor;
import io.opentelemetry.sdk.metrics.SdkMeterProvider;
import io.opentelemetry.sdk.metrics.export.PeriodicMetricReader;
import io.opentelemetry.sdk.resources.Resource;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;

/**
 * Owns the OpenTelemetry SDK and its OTLP/HTTP exporters for traces, metrics, and logs.
 *
 * <p>Register this runtime as a Spring bean so the SDK is closed when the application
 * context shuts down.
 */
public final class TelemetryRuntime implements AutoCloseable {
    private final OpenTelemetrySdk sdk;

    /**
     * Wraps an SDK instance, allowing applications or tests to supply configured providers.
     *
     * @param sdk OpenTelemetry SDK to manage
     * @throws NullPointerException if {@code sdk} is null
     */
    public TelemetryRuntime(OpenTelemetrySdk sdk) {
        this.sdk = Objects.requireNonNull(sdk, "sdk");
    }

    /**
     * Builds a runtime that sends all three signals to the configured collector.
     *
     * @param serviceName resource identity attached to exported telemetry
     * @param endpoint OTLP/HTTP collector base URL, for example
     *        {@code http://localhost:4318}
     * @return the configured telemetry runtime
     * @throws NullPointerException if either argument is null
     * @throws IllegalArgumentException if either argument is blank
     */
    public static TelemetryRuntime connect(String serviceName, String endpoint) {
        Objects.requireNonNull(serviceName, "serviceName");
        Objects.requireNonNull(endpoint, "endpoint");
        if (serviceName.isBlank()) {
            throw new IllegalArgumentException("serviceName must not be blank");
        }
        if (endpoint.isBlank()) {
            throw new IllegalArgumentException("endpoint must not be blank");
        }

        String baseEndpoint = endpoint.endsWith("/")
                ? endpoint.substring(0, endpoint.length() - 1)
                : endpoint;
        Resource resource = Resource.getDefault().merge(Resource.create(
                Attributes.of(AttributeKey.stringKey("service.name"), serviceName)));

        SdkTracerProvider tracerProvider = SdkTracerProvider.builder()
                .setResource(resource)
                .addSpanProcessor(BatchSpanProcessor.builder(
                        OtlpHttpSpanExporter.builder().setEndpoint(baseEndpoint + "/v1/traces").build())
                        .build())
                .build();
        SdkMeterProvider meterProvider = SdkMeterProvider.builder()
                .setResource(resource)
                .registerMetricReader(PeriodicMetricReader.builder(
                        OtlpHttpMetricExporter.builder().setEndpoint(baseEndpoint + "/v1/metrics").build())
                        .setInterval(Duration.ofSeconds(5))
                        .build())
                .build();
        SdkLoggerProvider loggerProvider = SdkLoggerProvider.builder()
                .setResource(resource)
                .addLogRecordProcessor(BatchLogRecordProcessor.builder(
                        OtlpHttpLogRecordExporter.builder().setEndpoint(baseEndpoint + "/v1/logs").build())
                        .build())
                .build();

        // All signal providers share a resource so the backend groups them under one service.
        return new TelemetryRuntime(OpenTelemetrySdk.builder()
                .setTracerProvider(tracerProvider)
                .setMeterProvider(meterProvider)
                .setLoggerProvider(loggerProvider)
                .build());
    }

    /**
     * Returns the API used by application components to record telemetry.
     *
     * @return the SDK-backed OpenTelemetry API
     */
    public OpenTelemetry openTelemetry() {
        return sdk;
    }

    /**
     * Flushes pending signals and shuts down the SDK providers and exporters.
     */
    @Override
    public void close() {
        sdk.close();
    }
}
