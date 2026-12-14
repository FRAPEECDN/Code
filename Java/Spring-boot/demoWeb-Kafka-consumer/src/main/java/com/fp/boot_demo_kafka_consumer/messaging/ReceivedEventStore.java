package com.fp.boot_demo_kafka_consumer.messaging;

import java.util.ArrayDeque;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class ReceivedEventStore {

    private static final int MAX_EVENTS = 100;

    private final ArrayDeque<SimpleEvent> events = new ArrayDeque<>();

    public synchronized void add(SimpleEvent event) {
        events.addFirst(event);
        if (events.size() > MAX_EVENTS) {
            events.removeLast();
        }
    }

    public synchronized List<SimpleEvent> getAll() {
        return List.copyOf(events);
    }
}
