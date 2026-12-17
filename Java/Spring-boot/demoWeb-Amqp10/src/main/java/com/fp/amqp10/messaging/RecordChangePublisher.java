package com.fp.amqp10.messaging;

import java.time.Instant;
import java.util.UUID;

import org.springframework.amqp.client.AmqpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.fp.amqp10.model.RecordDto;

@Component
public class RecordChangePublisher {
    private final AmqpClient amqpClient;
    private final String address;

    public RecordChangePublisher(
            AmqpClient amqpClient,
            @Value("${amqp10.address:/queues/simple-record-events}") String address) {
        this.amqpClient = amqpClient;
        this.address = address;
    }

    public void publish(String operation, RecordDto record) {
        RecordChangeEvent event = new RecordChangeEvent(
                UUID.randomUUID(),
                operation,
                record,
                Instant.now());
        amqpClient.to(address).body(event).send();
    }
}
