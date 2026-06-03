package com.campus.ticket.repository;

import com.campus.ticket.entity.CancelRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface CancelRecordRepository extends JpaRepository<CancelRecord, Long> {
    long countByUserIdAndCancelledAtAfter(Long userId, LocalDateTime since);
}
