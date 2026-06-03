package com.campus.ticket.repository;

import com.campus.ticket.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserId(Long userId);
    Optional<Order> findByOrderNo(String orderNo);
    List<Order> findByStatusAndCreatedAtBefore(String status, LocalDateTime time);
    List<Order> findByTicketTypeIdAndStatus(Long ticketTypeId, String status);
    List<Order> findByTicketTypeIdInAndStatus(List<Long> ticketTypeIds, String status);
}
