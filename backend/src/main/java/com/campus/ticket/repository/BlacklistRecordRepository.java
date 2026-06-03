package com.campus.ticket.repository;

import com.campus.ticket.entity.BlacklistRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BlacklistRecordRepository extends JpaRepository<BlacklistRecord, Long> {
    Optional<BlacklistRecord> findByUserId(Long userId);
}
