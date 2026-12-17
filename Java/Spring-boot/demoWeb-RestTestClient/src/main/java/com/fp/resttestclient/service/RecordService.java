package com.fp.resttestclient.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.fp.resttestclient.exception.RecordNotFoundException;
import com.fp.resttestclient.model.RecordDto;
import com.fp.resttestclient.repository.RecordRepository;

/**
 * Implements record CRUD behavior and translates missing records into HTTP
 * domain exceptions.
 */
@Service
public class RecordService {
    private final RecordRepository repository;

    public RecordService(RecordRepository repository) {
        this.repository = repository;
    }

    public List<RecordDto> findAll() {
        return repository.findAll();
    }

    public RecordDto findById(long id) {
        return repository.findById(id).orElseThrow(() -> new RecordNotFoundException(id));
    }

    public RecordDto create(RecordDto input) {
        return repository.create(input.name());
    }

    public RecordDto update(long id, RecordDto input) {
        return repository.update(id, input.name())
                .orElseThrow(() -> new RecordNotFoundException(id));
    }

    public void delete(long id) {
        if (!repository.delete(id)) {
            throw new RecordNotFoundException(id);
        }
    }
}
