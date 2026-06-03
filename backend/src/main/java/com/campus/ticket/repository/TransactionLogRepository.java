package com.campus.ticket.repository;

import com.campus.ticket.entity.TransactionLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface TransactionLogRepository extends JpaRepository<TransactionLog, Long> {
    List<TransactionLog> findByUserId(Long userId);
    List<TransactionLog> findByOrderId(Long orderId);
    List<TransactionLog> findByAction(String action);
    List<TransactionLog> findByUserIdAndCreatedAtBetween(Long userId, LocalDateTime start, LocalDateTime end);
    List<TransactionLog> findByUserIdOrderByCreatedAtDesc(Long userId);
    long countByUserIdAndAction(Long userId, String action);
    long countByUserIdAndActionAndCreatedAtAfter(Long userId, String action, LocalDateTime since);
}
