package com.fp.kafkaoutbox.messaging;

import java.time.Instant;
import java.util.UUID;

import com.fp.kafkaoutbox.model.RecordDto;

public record RecordChangeEvent(
        UUID eventId,
        String operation,
        RecordDto record,
        Instant occurredAt
) {
}
