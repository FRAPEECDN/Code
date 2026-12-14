package com.fp.boot_demo_kafka_consumer.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.fp.boot_demo_kafka_consumer.model.SimpleDto;

class ReceivedEventStoreTest {

    @Test
    void startsEmptyAndReturnsAnImmutableSnapshot() {
        ReceivedEventStore store = new ReceivedEventStore();
        SimpleEvent event = new SimpleEvent(
                UUID.randomUUID(),
                SimpleEvent.Operation.UPSERT,
                new SimpleDto(1, "apple"),
                Instant.EPOCH);

        assertEquals(0, store.getAll().size());
        store.add(event);
        var snapshot = store.getAll();

        assertEquals(1, snapshot.size());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.clear());
        assertEquals(1, store.getAll().size());
    }

    @Test
    void keepsNewestEventsFirstAndLimitsTheHistory() {
        ReceivedEventStore store = new ReceivedEventStore();
        for (int id = 1; id <= 101; id++) {
            store.add(new SimpleEvent(
                    UUID.randomUUID(),
                    SimpleEvent.Operation.UPSERT,
                    new SimpleDto(id, "record"),
                    Instant.EPOCH));
        }

        assertEquals(100, store.getAll().size());
        assertEquals(101, store.getAll().get(0).record().id());
        assertEquals(2, store.getAll().get(99).record().id());
    }
}
