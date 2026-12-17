package com.fp.boot_demo_web.integrated;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Collection;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import io.opentelemetry.sdk.metrics.data.MetricData;

/**
 * Exercises the Spring HTTP route and verifies the spans, metrics, and logs it emits.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "observability.mode=direct-sdk")
@ActiveProfiles("test")
@Import(TelemetryDemoTestConfiguration.class)
class TelemetryDemoIT {
    @Autowired
    private TelemetryDemoTestConfiguration.TelemetryHarness telemetry;

    @LocalServerPort
    private int port;

    @Test
    void successAndFailureRequestsExportAllThreeTelemetrySignals() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpResponse<String> response = client.send(
                request("integration-order"),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertEquals("processed integration-order", response.body());
        HttpResponse<String> failureResponse = client.send(
                request(""),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(409, failureResponse.statusCode());

        telemetry.sdk().getSdkTracerProvider().forceFlush();
        telemetry.sdk().getSdkMeterProvider().forceFlush();
        telemetry.sdk().getSdkLoggerProvider().forceFlush();

        assertEquals(2, telemetry.spans().getFinishedSpanItems().size());
        assertTrue(telemetry.spans().getFinishedSpanItems().stream()
                .anyMatch(span -> span.getStatus().getStatusCode().name().equals("ERROR")));

        Collection<MetricData> metrics = telemetry.metrics().collectAllMetrics();
        assertTrue(metrics.stream().anyMatch(metric -> metric.getName().equals("demo.items.processed")
                && metric.getLongSumData().getPoints().iterator().next().getValue() == 1));
        assertTrue(metrics.stream().anyMatch(metric -> metric.getName().equals("demo.items.failed")
                && metric.getLongSumData().getPoints().iterator().next().getValue() == 1));
        assertTrue(metrics.stream().anyMatch(metric -> metric.getName().equals("demo.item.processing.duration")
                && metric.getHistogramData().getPoints().iterator().next().getCount() == 2));

        assertTrue(telemetry.logs().getFinishedLogRecordItems().stream()
                .anyMatch(record -> record.getBody().asString().equals("Processed demo item")
                        && record.getSpanContext().isValid()));
        assertTrue(telemetry.logs().getFinishedLogRecordItems().stream()
                .anyMatch(record -> record.getBody().asString().equals("Failed to process demo item")
                        && record.getSpanContext().isValid()));
    }

    private HttpRequest request(String item) {
        URI endpoint = URI.create("http://localhost:" + port
                + "/api/observability/demo?item=" + item);
        return HttpRequest.newBuilder(endpoint).GET().build();
    }
}
