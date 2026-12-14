package com.fp.boot_demo_kafka_consumer.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fp.boot_demo_kafka_consumer.messaging.ReceivedEventStore;
import com.fp.boot_demo_kafka_consumer.messaging.SimpleEvent;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/events")
@Tag(name = "Kafka events", description = "Events received from the Kafka producer")
public class EventsController {

    private final ReceivedEventStore eventStore;

    public EventsController(ReceivedEventStore eventStore) {
        this.eventStore = eventStore;
    }

    @GetMapping
    @Operation(summary = "List received record events", description = "Returns up to the latest 100 Kafka events.")
    public List<SimpleEvent> getEvents() {
        return eventStore.getAll();
    }
}
