package com.fp.kafkaoutbox.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.ObjectMapper;
import com.fp.kafkaoutbox.messaging.RecordChangeEvent;
import com.fp.kafkaoutbox.model.OutboxEntity;
import com.fp.kafkaoutbox.model.OutboxEntity.OutboxStatus;
import com.fp.kafkaoutbox.repository.OutboxRepository;

@Service
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxRepository outbox;
    private final KafkaTemplate<String, RecordChangeEvent> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;
    private final int maxAttempts;

    public OutboxPublisher(
            OutboxRepository outbox,
            KafkaTemplate<String, RecordChangeEvent> kafkaTemplate,
            ObjectMapper objectMapper,
            @Value("${kafka-outbox.topic:record-changes}") String topic,
            @Value("${kafka-outbox.max-attempts:5}") int maxAttempts) {
        this.outbox = outbox;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
        this.maxAttempts = maxAttempts;
    }

    @Scheduled(fixedDelayString = "${kafka-outbox.poll-delay-ms:1000}")
    public void publishPendingEvents() {
        List<OutboxEntity> pending = outbox.findTop20ByStatusOrderByCreatedAt(OutboxStatus.PENDING);
        for (OutboxEntity event : pending) {
            publish(event);
        }
    }

    @Transactional
    public void publish(OutboxEntity event) {
        event.markAttempted();
        outbox.save(event);
        try {
            RecordChangeEvent payload = objectMapper.readValue(event.getPayload(), RecordChangeEvent.class);
            // Wait for the broker send result before marking this row as published.
            kafkaTemplate.send(topic, payload.record().id().toString(), payload).get();
            event.markPublished();
            outbox.save(event);
            log.info("Published outbox event {} on attempt {}", event.getEventId(), event.getAttempts());
        } catch (Exception exception) {
            if (event.getAttempts() >= maxAttempts) {
                event.markDeadLetter();
                outbox.save(event);
                log.error("Moved outbox event {} to DEAD_LETTER after {} attempts",
                        event.getEventId(), event.getAttempts(), exception);
            } else {
                log.warn("Failed to publish outbox event {} on attempt {}; will retry",
                        event.getEventId(), event.getAttempts(), exception);
            }
        }
    }
}
