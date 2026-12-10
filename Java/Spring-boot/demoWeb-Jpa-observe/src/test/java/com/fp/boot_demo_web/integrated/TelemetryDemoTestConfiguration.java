package com.fp.boot_demo_web.integrated;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import com.fp.boot_demo_web.observability.TelemetryRuntime;

import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.logs.export.SimpleLogRecordProcessor;
import io.opentelemetry.sdk.metrics.SdkMeterProvider;
import io.opentelemetry.sdk.testing.exporter.InMemoryLogRecordExporter;
import io.opentelemetry.sdk.testing.exporter.InMemoryMetricReader;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;

/**
 * Replaces network exporters with in-memory exporters for the Spring integration test.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TelemetryDemoTestConfiguration {
    /**
     * Holds test exporters and the SDK used by the running Spring application context.
     */
    public static final class TelemetryHarness {
        private final OpenTelemetrySdk sdk;
        private final InMemorySpanExporter spans;
        private final InMemoryMetricReader metrics;
        private final InMemoryLogRecordExporter logs;

        private TelemetryHarness(
                OpenTelemetrySdk sdk,
                InMemorySpanExporter spans,
                InMemoryMetricReader metrics,
                InMemoryLogRecordExporter logs) {
            this.sdk = sdk;
            this.spans = spans;
            this.metrics = metrics;
            this.logs = logs;
        }

        public OpenTelemetrySdk sdk() {
            return sdk;
        }

        public InMemorySpanExporter spans() {
            return spans;
        }

        public InMemoryMetricReader metrics() {
            return metrics;
        }

        public InMemoryLogRecordExporter logs() {
            return logs;
        }
    }

    @Bean
    TelemetryHarness telemetryHarness() {
        InMemorySpanExporter spans = InMemorySpanExporter.create();
        InMemoryMetricReader metrics = InMemoryMetricReader.create();
        InMemoryLogRecordExporter logs = InMemoryLogRecordExporter.create();

        SdkTracerProvider tracerProvider = SdkTracerProvider.builder()
                .addSpanProcessor(SimpleSpanProcessor.create(spans))
                .build();
        SdkMeterProvider meterProvider = SdkMeterProvider.builder()
                .registerMetricReader(metrics)
                .build();
        SdkLoggerProvider loggerProvider = SdkLoggerProvider.builder()
                .addLogRecordProcessor(SimpleLogRecordProcessor.create(logs))
                .build();
        OpenTelemetrySdk sdk = OpenTelemetrySdk.builder()
                .setTracerProvider(tracerProvider)
                .setMeterProvider(meterProvider)
                .setLoggerProvider(loggerProvider)
                .build();

        return new TelemetryHarness(sdk, spans, metrics, logs);
    }

    @Bean
    TelemetryRuntime telemetryRuntime(TelemetryHarness telemetryHarness) {
        return new TelemetryRuntime(telemetryHarness.sdk());
    }
}
