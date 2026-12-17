package com.fp.kafkaoutbox.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fp.kafkaoutbox.model.InboxEntity;

public interface InboxRepository extends JpaRepository<InboxEntity, UUID> {
}
