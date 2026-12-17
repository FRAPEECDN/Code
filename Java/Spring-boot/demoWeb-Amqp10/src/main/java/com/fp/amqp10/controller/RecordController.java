package com.fp.amqp10.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.fp.amqp10.messaging.RecordChangePublisher;
import com.fp.amqp10.messaging.RecordChangeEvent;
import com.fp.amqp10.messaging.ReceivedEventStore;
import com.fp.amqp10.model.RecordDto;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/records")
public class RecordController {
    private final Map<Long, RecordDto> records = new ConcurrentHashMap<>();
    private final RecordChangePublisher publisher;
    private final ReceivedEventStore eventStore;
    private long nextId;

    public RecordController(RecordChangePublisher publisher, ReceivedEventStore eventStore) {
        this.publisher = publisher;
        this.eventStore = eventStore;
    }

    @GetMapping
    public List<RecordDto> findAll() {
        return new ArrayList<>(records.values());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecordDto create(@Valid @RequestBody RecordDto input) {
        long id = ++nextId;
        RecordDto saved = new RecordDto(id, input.name());
        records.put(id, saved);
        publisher.publish("CREATE", saved);
        return saved;
    }

    @PutMapping("/{id}")
    public RecordDto update(@PathVariable Long id, @Valid @RequestBody RecordDto input) {
        if (!records.containsKey(id)) {
            throw new IllegalArgumentException("Record not found: " + id);
        }
        RecordDto saved = new RecordDto(id, input.name());
        records.put(id, saved);
        publisher.publish("UPDATE", saved);
        return saved;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        RecordDto removed = records.remove(id);
        if (removed == null) {
            throw new IllegalArgumentException("Record not found: " + id);
        }
        publisher.publish("DELETE", removed);
    }

    @GetMapping("/events")
    public List<RecordChangeEvent> events() {
        return eventStore.findAll();
    }
}
