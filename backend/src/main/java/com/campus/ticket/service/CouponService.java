package com.campus.ticket.service;

import com.campus.ticket.entity.Coupon;
import com.campus.ticket.entity.Event;
import com.campus.ticket.entity.Order;
import com.campus.ticket.entity.TicketType;
import com.campus.ticket.repository.CouponRepository;
import com.campus.ticket.repository.EventRepository;
import com.campus.ticket.repository.OrderRepository;
import com.campus.ticket.repository.TicketTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CouponService {
    private final CouponRepository couponRepository;
    private final EventRepository eventRepository;
    private final OrderRepository orderRepository;
    private final TicketTypeRepository ticketTypeRepository;

    public CouponService(CouponRepository couponRepository, EventRepository eventRepository,
                         OrderRepository orderRepository, TicketTypeRepository ticketTypeRepository) {
        this.couponRepository = couponRepository;
        this.eventRepository = eventRepository;
        this.orderRepository = orderRepository;
        this.ticketTypeRepository = ticketTypeRepository;
    }

    @Transactional
    public Coupon claimCoupon(Long userId, Long eventId) {
        long count = couponRepository.countByUserIdAndEventId(userId, eventId);
        if (count > 0) {
            throw new RuntimeException("每个活动只能领取一张优惠券");
        }

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("活动不存在"));

        if (!verifyUserParticipation(userId, eventId)) {
            throw new RuntimeException("需先购票参与活动才能领取优惠券");
        }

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

    private boolean verifyUserParticipation(Long userId, Long eventId) {
        List<TicketType> ticketTypes = ticketTypeRepository.findByEventId(eventId);
        if (ticketTypes.isEmpty()) return false;

        List<Long> ticketTypeIds = ticketTypes.stream()
                .map(TicketType::getId)
                .collect(Collectors.toList());

        List<Order> paidOrders = orderRepository.findByTicketTypeIdInAndStatus(ticketTypeIds, "PAID");
        return paidOrders.stream().anyMatch(order -> order.getUserId().equals(userId));
    }

    public List<Coupon> getMyCoupons(Long userId) {
        return couponRepository.findByUserId(userId);
    }

    public boolean hasCouponForEvent(Long userId, Long eventId) {
        return couponRepository.countByUserIdAndEventId(userId, eventId) > 0;
    }
}
