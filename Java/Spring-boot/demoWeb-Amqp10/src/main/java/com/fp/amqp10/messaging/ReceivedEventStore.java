package com.fp.amqp10.messaging;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class ReceivedEventStore {
    private static final int MAX_EVENTS = 100;
    private final Deque<RecordChangeEvent> events = new ArrayDeque<>();

    public synchronized void add(RecordChangeEvent event) {
        events.addFirst(event);
        while (events.size() > MAX_EVENTS) {
            events.removeLast();
        }
    }

    public synchronized List<RecordChangeEvent> findAll() {
        return List.copyOf(events);
    }

    public synchronized void clear() {
        events.clear();
    }
}
