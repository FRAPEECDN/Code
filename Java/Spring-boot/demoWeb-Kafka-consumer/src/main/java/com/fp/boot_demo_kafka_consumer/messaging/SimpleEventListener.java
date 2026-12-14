package com.fp.boot_demo_kafka_consumer.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class SimpleEventListener {

    private static final Logger log = LoggerFactory.getLogger(SimpleEventListener.class);

    private final ReceivedEventStore eventStore;

    public SimpleEventListener(ReceivedEventStore eventStore) {
        this.eventStore = eventStore;
    }

    @KafkaListener(topics = SimpleEvent.TOPIC)
    public void receive(SimpleEvent event) {
        eventStore.add(event);
        log.info("Received {} event for simple record {}", event.operation(), event.record().id());
    }
}
