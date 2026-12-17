package com.fp.kafkaoutbox.controller;

import java.util.List;

import org.springframework.data.domain.Sort;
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

import com.fp.kafkaoutbox.model.OutboxEntity;
import com.fp.kafkaoutbox.model.RecordDto;
import com.fp.kafkaoutbox.repository.OutboxRepository;
import com.fp.kafkaoutbox.repository.RecordRepository;
import com.fp.kafkaoutbox.service.RecordService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class RecordController {
    private final RecordRepository records;
    private final OutboxRepository outbox;
    private final RecordService service;

    public RecordController(RecordRepository records, OutboxRepository outbox, RecordService service) {
        this.records = records;
        this.outbox = outbox;
        this.service = service;
    }

    @GetMapping("/records")
    public List<RecordDto> findAll() {
        return records.findAll(Sort.by("id")).stream()
                .map(record -> new RecordDto(record.getId(), record.getName()))
                .toList();
    }

    @PostMapping("/records")
    @ResponseStatus(HttpStatus.CREATED)
    public RecordDto create(@Valid @RequestBody RecordDto input) {
        return service.create(input);
    }

    @PutMapping("/records/{id}")
    public RecordDto update(@PathVariable Long id, @Valid @RequestBody RecordDto input) {
        return service.update(id, input);
    }

    @DeleteMapping("/records/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @GetMapping("/outbox")
    public List<OutboxEntity> outbox() {
        return outbox.findAll(Sort.by("id"));
    }
}
