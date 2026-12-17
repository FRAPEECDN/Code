package com.fp.kafkaoutbox.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "inbox")
public class InboxEntity {
    @Id
    private UUID eventId;

    @Column(nullable = false)
    private Instant receivedAt = Instant.now();

    protected InboxEntity() {
    }

    public InboxEntity(UUID eventId) {
        this.eventId = eventId;
    }
}
