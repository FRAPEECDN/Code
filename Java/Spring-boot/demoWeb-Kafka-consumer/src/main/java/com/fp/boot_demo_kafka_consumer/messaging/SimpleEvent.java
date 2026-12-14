package com.fp.boot_demo_kafka_consumer.messaging;

import java.time.Instant;
import java.util.UUID;

import com.fp.boot_demo_kafka_consumer.model.SimpleDto;

public record SimpleEvent(
        UUID eventId,
        Operation operation,
        SimpleDto record,
        Instant occurredAt) {

    public static final String TOPIC = "simple-record-events";

    public enum Operation {
        UPSERT,
        DELETE
    }
}
