package com.fp.amqp10.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.fp.amqp10.model.RecordDto;

class RecordChangeListenerTest {
    @Test
    void listenerStoresReceivedEvent() {
        ReceivedEventStore store = new ReceivedEventStore();
        RecordChangeListener listener = new RecordChangeListener(store);
        RecordChangeEvent event = new RecordChangeEvent(
                UUID.randomUUID(), "UPSERT", new RecordDto(1L, "apple"), Instant.now());

        listener.receive(event);

        assertThat(store.findAll()).containsExactly(event);
    }
}
