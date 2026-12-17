package com.fp.kafkaoutbox.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.fp.kafkaoutbox.messaging.RecordChangeEvent;
import com.fp.kafkaoutbox.model.OutboxEntity;
import com.fp.kafkaoutbox.model.RecordDto;
import com.fp.kafkaoutbox.model.RecordEntity;
import com.fp.kafkaoutbox.repository.OutboxRepository;
import com.fp.kafkaoutbox.repository.RecordRepository;

@Service
public class RecordService {
    private final RecordRepository records;
    private final OutboxRepository outbox;
    private final ObjectMapper objectMapper;

    public RecordService(RecordRepository records, OutboxRepository outbox, ObjectMapper objectMapper) {
        this.records = records;
        this.outbox = outbox;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public RecordDto create(RecordDto input) {
        RecordEntity saved = records.save(new RecordEntity(input.name()));
        RecordDto dto = new RecordDto(saved.getId(), saved.getName());
        addOutbox("CREATE", dto);
        return dto;
    }

    @Transactional
    public RecordDto update(Long id, RecordDto input) {
        RecordEntity record = records.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Record not found: " + id));
        record.setName(input.name());
        RecordDto dto = new RecordDto(record.getId(), record.getName());
        addOutbox("UPDATE", dto);
        return dto;
    }

    @Transactional
    public void delete(Long id) {
        RecordEntity record = records.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Record not found: " + id));
        records.delete(record);
        addOutbox("DELETE", new RecordDto(id, record.getName()));
    }

    private void addOutbox(String operation, RecordDto dto) {
        RecordChangeEvent event = new RecordChangeEvent(
                UUID.randomUUID(), operation, dto, Instant.now());
        try {
            // This method runs inside the caller's transaction, so the record and publish intent commit together.
            outbox.save(new OutboxEntity(event.eventId(), objectMapper.writeValueAsString(event)));
        } catch (JacksonException exception) {
            throw new IllegalStateException("Could not serialize outbox event", exception);
        }
    }
}
