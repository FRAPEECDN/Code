package com.fp.kafkaoutbox.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fp.kafkaoutbox.model.RecordEntity;

public interface RecordRepository extends JpaRepository<RecordEntity, Long> {
}
