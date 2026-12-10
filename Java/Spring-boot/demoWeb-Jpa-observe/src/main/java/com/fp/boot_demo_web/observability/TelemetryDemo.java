package com.fp.boot_demo_web.observability;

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
 * Manually instruments a small item-processing operation with OpenTelemetry.
 *
 * <p>Each attempt records an internal span, an outcome counter, a duration histogram, and a
 * log record correlated with the span.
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
     * Creates the instruments from the application's OpenTelemetry SDK.
     *
     * @param openTelemetry SDK-backed API
     * @throws NullPointerException if {@code openTelemetry} is null
     */
    public TelemetryDemo(OpenTelemetry openTelemetry) {
        Objects.requireNonNull(openTelemetry, "openTelemetry");
        tracer = openTelemetry.getTracer("demoWeb-Jpa-observe");
        logger = openTelemetry.getLogsBridge().get("demoWeb-Jpa-observe");
        Meter meter = openTelemetry.getMeter("demoWeb-Jpa-observe");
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
     * Processes an item and emits success or failure telemetry.
     *
     * <p>Invalid input is deliberately checked inside the span so the demo records a failed
     * span, counter, and error log before rethrowing the exception. The duration histogram
     * records every attempt.
     *
     * @param item non-blank item identifier
     * @return a message confirming the item was processed
     * @throws IllegalArgumentException if {@code item} is null or blank
     */
    public String process(String item) {
        Span span = tracer.spanBuilder("demo.process_item")
                .setSpanKind(SpanKind.INTERNAL)
                .startSpan();
        long startTime = System.nanoTime();

        // Making this span current allows its trace context to accompany each log record.
        try (Scope ignored = span.makeCurrent()) {
            if (item == null || item.isBlank()) {
                throw new IllegalArgumentException("item must not be blank");
            }

            span.setAttribute(ITEM, item);
            span.setAttribute(OUTCOME, "success");
            processedItems.add(1, Attributes.of(OUTCOME, "success"));
            logger.logRecordBuilder()
                    .setContext(span.storeInContext(Context.current()))
                    .setSeverity(Severity.INFO)
                    .setBody("Processed demo item")
                    .setAttribute(ITEM, item)
                    .emit();
            return "processed " + item;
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
            // End the span and observe duration regardless of whether processing succeeds.
            processingDuration.record((System.nanoTime() - startTime) / 1_000_000.0);
            span.end();
        }
    }
}
