package com.campus.ticket.repository;

import com.campus.ticket.entity.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, Long> {
    List<Coupon> findByUserId(Long userId);
    Optional<Coupon> findByCode(String code);
    List<Coupon> findByEventIdAndStatus(Long eventId, String status);
    long countByUserIdAndEventId(Long userId, Long eventId);
}
