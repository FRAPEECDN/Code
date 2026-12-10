package foundation.observe;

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
 * Owns an OpenTelemetry SDK configured to export traces, metrics, and logs over OTLP/HTTP.
 *
 * <p>Close the runtime after the application has finished recording telemetry so buffered
 * signals are flushed before the SDK shuts down.
 */
public final class TelemetryRuntime implements AutoCloseable {
    private final OpenTelemetrySdk openTelemetry;

    private TelemetryRuntime(OpenTelemetrySdk openTelemetry) {
        this.openTelemetry = openTelemetry;
    }

    /**
     * Creates an SDK that exports all three telemetry signals to an OTLP/HTTP collector.
     *
     * <p>The collector base URL is extended with the standard {@code /v1/traces},
     * {@code /v1/metrics}, and {@code /v1/logs} paths. A trailing slash on the base URL is
     * accepted.
     *
     * @param serviceName value for the {@code service.name} resource attribute
     * @param endpoint collector base URL, such as {@code http://localhost:4318}
     * @return a runtime whose SDK providers and exporters are ready to use
     * @throws NullPointerException if {@code serviceName} or {@code endpoint} is null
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

        // Batch spans and logs to reduce export overhead; metrics are collected periodically.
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

        // One SDK shares the same resource identity across all three signal providers.
        return new TelemetryRuntime(OpenTelemetrySdk.builder()
                .setTracerProvider(tracerProvider)
                .setMeterProvider(meterProvider)
                .setLoggerProvider(loggerProvider)
                .build());
    }

    /**
     * Returns the API used by application code to create spans, instruments, and log records.
     *
     * @return the OpenTelemetry API backed by this runtime's configured SDK
     */
    public OpenTelemetry openTelemetry() {
        return openTelemetry;
    }

    /**
     * Flushes pending telemetry and shuts down the SDK providers and exporters.
     */
    @Override
    public void close() {
        openTelemetry.close();
    }
}
