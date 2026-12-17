package com.fp.kafkaoutbox.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.fp.kafkaoutbox.service.InboxService;

@Component
public class RecordChangeListener {
    private static final Logger log = LoggerFactory.getLogger(RecordChangeListener.class);

    private final InboxService inbox;

    public RecordChangeListener(InboxService inbox) {
        this.inbox = inbox;
    }

    @KafkaListener(topics = "${kafka-outbox.topic:record-changes}")
    public void receive(RecordChangeEvent event) {
        if (inbox.receiveOnce(event)) {
            log.info("Applied {} event {} for record {}",
                    event.operation(), event.eventId(), event.record().id());
        } else {
            log.info("Ignored duplicate event {}", event.eventId());
        }
    }
}
