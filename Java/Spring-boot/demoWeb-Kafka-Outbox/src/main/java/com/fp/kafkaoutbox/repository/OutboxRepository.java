package com.fp.kafkaoutbox.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fp.kafkaoutbox.model.OutboxEntity;
import com.fp.kafkaoutbox.model.OutboxEntity.OutboxStatus;

public interface OutboxRepository extends JpaRepository<OutboxEntity, Long> {
    List<OutboxEntity> findTop20ByStatusOrderByCreatedAt(OutboxStatus status);
}
