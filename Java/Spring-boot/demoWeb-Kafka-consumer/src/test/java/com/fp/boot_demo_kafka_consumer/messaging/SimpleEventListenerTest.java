package com.fp.boot_demo_kafka_consumer.messaging;

import static org.mockito.Mockito.verify;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fp.boot_demo_kafka_consumer.model.SimpleDto;

@ExtendWith(MockitoExtension.class)
class SimpleEventListenerTest {

    @Mock
    private ReceivedEventStore eventStore;

    @InjectMocks
    private SimpleEventListener listener;

    @Test
    void storesReceivedEvents() {
        SimpleEvent event = new SimpleEvent(
                UUID.randomUUID(),
                SimpleEvent.Operation.UPSERT,
                new SimpleDto(12, "apple"),
                Instant.parse("2026-01-01T10:00:00Z"));

        listener.receive(event);

        verify(eventStore).add(event);
    }
}
