package com.fp.boot_demo_web.messaging;

import java.time.Instant;
import java.util.UUID;

import com.fp.boot_demo_web.model.dto.SimpleDto;

/**
 * Kafka event describing a created, updated, or deleted simple record.
 */
public record SimpleEvent(
        UUID eventId,
        Operation operation,
        SimpleDto record,
        Instant occurredAt) {

    public static final String TOPIC = "simple-record-events";

    public SimpleEvent(Operation operation, SimpleDto record) {
        this(UUID.randomUUID(), operation, record, Instant.now());
    }

    public enum Operation {
        UPSERT,
        DELETE
    }
}
