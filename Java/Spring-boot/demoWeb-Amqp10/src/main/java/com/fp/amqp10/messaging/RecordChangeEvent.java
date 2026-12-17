package com.fp.amqp10.messaging;

import java.time.Instant;
import java.util.UUID;

import com.fp.amqp10.model.RecordDto;

public record RecordChangeEvent(
        UUID eventId,
        String operation,
        RecordDto record,
        Instant occurredAt
) {
}
