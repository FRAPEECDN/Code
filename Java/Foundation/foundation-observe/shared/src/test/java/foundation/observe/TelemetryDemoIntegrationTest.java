package foundation.observe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.logs.export.SimpleLogRecordProcessor;
import io.opentelemetry.sdk.metrics.SdkMeterProvider;
import io.opentelemetry.sdk.metrics.data.MetricData;
import io.opentelemetry.sdk.testing.exporter.InMemoryLogRecordExporter;
import io.opentelemetry.sdk.testing.exporter.InMemoryMetricReader;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;

class TelemetryDemoIntegrationTest {
        // Exercises the application instrumentation and SDK providers without requiring
        // a collector.
        @Test
        void recordsSpansMetricsAndLogsThroughTheSdkPipeline() {
                InMemorySpanExporter spanExporter = InMemorySpanExporter.create();
                InMemoryMetricReader metricReader = InMemoryMetricReader.create();
                InMemoryLogRecordExporter logExporter = InMemoryLogRecordExporter.create();

                SdkTracerProvider tracerProvider = SdkTracerProvider.builder()
                                .addSpanProcessor(SimpleSpanProcessor.create(spanExporter))
                                .build();
                SdkMeterProvider meterProvider = SdkMeterProvider.builder()
                                .registerMetricReader(metricReader)
                                .build();
                SdkLoggerProvider loggerProvider = SdkLoggerProvider.builder()
                                .addLogRecordProcessor(SimpleLogRecordProcessor.create(logExporter))
                                .build();
                OpenTelemetrySdk openTelemetry = OpenTelemetrySdk.builder()
                                .setTracerProvider(tracerProvider)
                                .setMeterProvider(meterProvider)
                                .setLoggerProvider(loggerProvider)
                                .build();

                try {
                        TelemetryDemo demo = new TelemetryDemo(openTelemetry);
                        assertEquals("processed integration-order", demo.process("integration-order"));
                        assertThrows(IllegalArgumentException.class, () -> demo.process(""));
                        openTelemetry.getSdkTracerProvider().forceFlush();
                        openTelemetry.getSdkMeterProvider().forceFlush();
                        openTelemetry.getSdkLoggerProvider().forceFlush();

                        assertEquals(2, spanExporter.getFinishedSpanItems().size());
                        assertEquals(1, spanExporter.getFinishedSpanItems().stream()
                                        .filter(span -> span.getStatus().getStatusCode().name().equals("ERROR"))
                                        .count());

                        Collection<MetricData> metrics = metricReader.collectAllMetrics();
                        List<String> metricNames = metrics.stream()
                                        .map(metric -> metric.getName())
                                        .collect(Collectors.toList());
                        assertTrue(metricNames.contains("demo.items.processed"));
                        assertTrue(metricNames.contains("demo.items.failed"));
                        assertTrue(metricNames.contains("demo.item.processing.duration"));
                        assertEquals(1, metrics.stream()
                                        .filter(metric -> metric.getName().equals("demo.items.processed"))
                                        .findFirst().orElseThrow()
                                        .getLongSumData().getPoints().iterator().next().getValue());
                        assertEquals(1, metrics.stream()
                                        .filter(metric -> metric.getName().equals("demo.items.failed"))
                                        .findFirst().orElseThrow()
                                        .getLongSumData().getPoints().iterator().next().getValue());
                        assertEquals(2, metrics.stream()
                                        .filter(metric -> metric.getName().equals("demo.item.processing.duration"))
                                        .findFirst().orElseThrow()
                                        .getHistogramData().getPoints().iterator().next().getCount());

                        var logRecords = logExporter.getFinishedLogRecordItems();
                        List<String> logBodies = logRecords.stream()
                                        .map(record -> record.getBodyValue().asString())
                                        .collect(Collectors.toList());
                        assertTrue(logBodies.contains("Processed demo item"));
                        assertTrue(logBodies.contains("Failed to process demo item"));
                        assertFalse(logRecords.isEmpty());
                        assertTrue(logRecords.stream().allMatch(record -> record.getSpanContext().isValid()));
                } finally {
                        openTelemetry.close();
                }
        }
}
