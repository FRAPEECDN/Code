package com.fp.kafkaoutbox.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "outbox")
public class OutboxEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private UUID eventId;

    @Column(nullable = false)
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OutboxStatus status = OutboxStatus.PENDING;

    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected OutboxEntity() {
    }

    public OutboxEntity(UUID eventId, String payload) {
        this.eventId = eventId;
        this.payload = payload;
    }

    public Long getId() {
        return id;
    }

    public UUID getEventId() {
        return eventId;
    }

    public String getPayload() {
        return payload;
    }

    public OutboxStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void markAttempted() {
        attempts++;
    }

    public void markPublished() {
        status = OutboxStatus.PUBLISHED;
    }

    public void markDeadLetter() {
        status = OutboxStatus.DEAD_LETTER;
    }

    public enum OutboxStatus {
        PENDING,
        PUBLISHED,
        DEAD_LETTER
    }
}
