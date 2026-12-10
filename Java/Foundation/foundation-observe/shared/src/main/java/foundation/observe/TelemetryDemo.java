package foundation.observe;

import java.util.Objects;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.logs.Logger;
import io.opentelemetry.api.logs.Severity;
import io.opentelemetry.api.metrics.DoubleHistogram;
import io.opentelemetry.api.metrics.LongCounter;
import io.opentelemetry.api.metrics.Meter;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;

/**
 * Demonstrates manual OpenTelemetry instrumentation around a small item-processing operation.
 *
 * <p>Each attempt creates a span, records its outcome and duration as metrics, and emits a
 * log record correlated with that span.
 */
public final class TelemetryDemo {
    private static final AttributeKey<String> ITEM = AttributeKey.stringKey("demo.item");
    private static final AttributeKey<String> OUTCOME = AttributeKey.stringKey("demo.outcome");
    private static final AttributeKey<String> ERROR_MESSAGE = AttributeKey.stringKey("error.message");

    private final Tracer tracer;
    private final Logger logger;
    private final LongCounter processedItems;
    private final LongCounter failedItems;
    private final DoubleHistogram processingDuration;

    /**
     * Creates the demo's tracer, logger, counters, and duration histogram.
     *
     * @param openTelemetry API from the SDK or a test implementation
     * @throws NullPointerException if {@code openTelemetry} is null
     */
    public TelemetryDemo(OpenTelemetry openTelemetry) {
        Objects.requireNonNull(openTelemetry, "openTelemetry");
        tracer = openTelemetry.getTracer("foundation.observe");
        logger = openTelemetry.getLogsBridge().get("foundation.observe");
        Meter meter = openTelemetry.getMeter("foundation.observe");
        processedItems = meter.counterBuilder("demo.items.processed")
                .setDescription("Number of successfully processed demo items")
                .setUnit("{item}")
                .build();
        failedItems = meter.counterBuilder("demo.items.failed")
                .setDescription("Number of demo items that failed processing")
                .setUnit("{item}")
                .build();
        processingDuration = meter.histogramBuilder("demo.item.processing.duration")
                .setDescription("Time spent processing a demo item")
                .setUnit("ms")
                .build();
    }

    /**
     * Processes one item and records the attempt through all three telemetry signals.
     *
     * <p>A blank or null item is treated as an operation failure: its span is marked as an
     * error, a failure counter and error log are recorded, and the exception is rethrown.
     * The duration histogram includes both successful and failed attempts.
     *
     * @param item non-blank item identifier to process
     * @return a demonstration result prefixed with {@code "processed "}
     * @throws IllegalArgumentException if {@code item} is null or blank
     */
    public String process(String item) {
        Span span = tracer.spanBuilder("demo.process_item")
                .setSpanKind(SpanKind.INTERNAL)
                .startSpan();
        long startTime = System.nanoTime();

        // Making the span current scopes child work and lets its context be attached to logs.
        try (Scope ignored = span.makeCurrent()) {
            if (item == null || item.isBlank()) {
                throw new IllegalArgumentException("item must not be blank");
            }

            String result = "processed " + item;
            span.setAttribute(ITEM, item);
            span.setAttribute(OUTCOME, "success");
            processedItems.add(1, Attributes.of(OUTCOME, "success"));
            logger.logRecordBuilder()
                    .setContext(span.storeInContext(Context.current()))
                    .setSeverity(Severity.INFO)
                    .setBody("Processed demo item")
                    .setAttribute(ITEM, item)
                    .emit();
            return result;
        } catch (RuntimeException failure) {
            span.recordException(failure);
            span.setStatus(StatusCode.ERROR, failure.getMessage());
            span.setAttribute(OUTCOME, "failure");
            failedItems.add(1, Attributes.of(OUTCOME, "failure"));
            logger.logRecordBuilder()
                    .setContext(span.storeInContext(Context.current()))
                    .setSeverity(Severity.ERROR)
                    .setBody("Failed to process demo item")
                    .setAttribute(OUTCOME, "failure")
                    .setAttribute(ERROR_MESSAGE, failure.getMessage())
                    .emit();
            throw failure;
        } finally {
            // Record duration and end the span on both success and failure.
            processingDuration.record((System.nanoTime() - startTime) / 1_000_000.0);
            span.end();
        }
    }
}
