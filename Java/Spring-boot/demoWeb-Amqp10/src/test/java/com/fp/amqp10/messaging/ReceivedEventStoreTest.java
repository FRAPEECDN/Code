package com.fp.amqp10.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fp.amqp10.model.RecordDto;

class ReceivedEventStoreTest {
    private ReceivedEventStore store;

    @BeforeEach
    void setUp() {
        store = new ReceivedEventStore();
    }

    @Test
    void storesEventsNewestFirstAndLimitsHistory() {
        for (int id = 1; id <= 101; id++) {
            store.add(new RecordChangeEvent(
                    UUID.randomUUID(),
                    "CREATE",
                    new RecordDto((long) id, "record-" + id),
                    Instant.now()));
        }

        assertThat(store.findAll()).hasSize(100);
        assertThat(store.findAll().getFirst().record().id()).isEqualTo(101L);
    }

    @Test
    void clearsStoredEvents() {
        store.add(new RecordChangeEvent(
                UUID.randomUUID(), "CREATE", new RecordDto(1L, "apple"), Instant.now()));

        store.clear();

        assertThat(store.findAll()).isEmpty();
    }
}
