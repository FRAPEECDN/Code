package com.fp.resttestclient.controller;

import java.util.List;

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

import com.fp.resttestclient.model.RecordDto;
import com.fp.resttestclient.service.RecordService;

import jakarta.validation.Valid;

/**
 * Exposes CRUD operations for the records managed by this demonstration.
 */
@RestController
@RequestMapping("/api/records")
public class RecordController {
    private final RecordService service;

    public RecordController(RecordService service) {
        this.service = service;
    }

    @GetMapping
    public List<RecordDto> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public RecordDto findById(@PathVariable long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecordDto create(@Valid @RequestBody RecordDto input) {
        return service.create(input);
    }

    @PutMapping("/{id}")
    public RecordDto update(@PathVariable long id, @Valid @RequestBody RecordDto input) {
        return service.update(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        service.delete(id);
    }
}
