package com.fp.amqp10.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.client.annotation.AmqpListener;
import org.springframework.stereotype.Component;

@Component
public class RecordChangeListener {
    private static final Logger log = LoggerFactory.getLogger(RecordChangeListener.class);

    private final ReceivedEventStore eventStore;

    public RecordChangeListener(ReceivedEventStore eventStore) {
        this.eventStore = eventStore;
    }

    @AmqpListener(addresses = "${amqp10.address:/queues/simple-record-events}")
    public void receive(RecordChangeEvent event) {
        eventStore.add(event);
        log.info("Received {} event {} for record {}",
                event.operation(), event.eventId(), event.record().id());
    }
}
