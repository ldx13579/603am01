package com.campus.ticket.repository;

import com.campus.ticket.entity.CheckinRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CheckinRecordRepository extends JpaRepository<CheckinRecord, Long> {
    Optional<CheckinRecord> findByOrderId(Long orderId);
    List<CheckinRecord> findAllByOrderIdIn(List<Long> orderIds);
    long countByOrderIdIn(List<Long> orderIds);
    long countByOrderIdInAndCheckinTimeBetween(List<Long> orderIds, LocalDateTime start, LocalDateTime end);
}
