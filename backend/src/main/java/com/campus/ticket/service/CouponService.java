package com.campus.ticket.service;

import com.campus.ticket.entity.Coupon;
import com.campus.ticket.entity.Event;
import com.campus.ticket.repository.CouponRepository;
import com.campus.ticket.repository.EventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class CouponService {
    private final CouponRepository couponRepository;
    private final EventRepository eventRepository;

    public CouponService(CouponRepository couponRepository, EventRepository eventRepository) {
        this.couponRepository = couponRepository;
        this.eventRepository = eventRepository;
    }

    @Transactional
    public Coupon claimCoupon(Long userId, Long eventId) {
        long count = couponRepository.countByUserIdAndEventId(userId, eventId);
        if (count > 0) {
            throw new RuntimeException("每个活动只能领取一张优惠券");
        }
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("活动不存在"));

        Coupon coupon = new Coupon();
        coupon.setUserId(userId);
        coupon.setEventId(eventId);
        coupon.setCode("CP" + eventId + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        coupon.setDiscount(new BigDecimal("10"));
        coupon.setDiscountType("FIXED");
        coupon.setStatus("CLAIMED");
        coupon.setClaimedAt(LocalDateTime.now());
        coupon.setExpireAt(event.getEventTime().plusDays(1));
        return couponRepository.save(coupon);
    }

    public List<Coupon> getMyCoupons(Long userId) {
        return couponRepository.findByUserId(userId);
    }

    public boolean hasCouponForEvent(Long userId, Long eventId) {
        return couponRepository.countByUserIdAndEventId(userId, eventId) > 0;
    }
}
