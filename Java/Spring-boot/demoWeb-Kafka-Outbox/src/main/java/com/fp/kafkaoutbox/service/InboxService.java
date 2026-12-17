package com.fp.kafkaoutbox.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fp.kafkaoutbox.messaging.RecordChangeEvent;
import com.fp.kafkaoutbox.model.InboxEntity;
import com.fp.kafkaoutbox.repository.InboxRepository;

@Service
public class InboxService {
    private final InboxRepository inbox;

    public InboxService(InboxRepository inbox) {
        this.inbox = inbox;
    }

    @Transactional
    public boolean receiveOnce(RecordChangeEvent event) {
        if (inbox.existsById(event.eventId())) {
            return false;
        }
        try {
            inbox.saveAndFlush(new InboxEntity(event.eventId()));
            return true;
        } catch (DataIntegrityViolationException ignored) {
            // A concurrent duplicate can pass existsById; the unique event ID is the final duplicate guard.
            return false;
        }
    }
}
