package com.campus.ticket.controller;

import com.campus.ticket.entity.Coupon;
import com.campus.ticket.service.CouponService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/coupons")
public class CouponController {
    private final CouponService couponService;

    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    @PostMapping("/claim")
    public ResponseEntity<?> claimCoupon(@RequestBody Map<String, Long> body, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("currentUserId");
            Long eventId = body.get("eventId");
            Coupon coupon = couponService.claimCoupon(userId, eventId);
            return ResponseEntity.ok(coupon);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/my")
    public ResponseEntity<?> getMyCoupons(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        List<Coupon> coupons = couponService.getMyCoupons(userId);
        return ResponseEntity.ok(coupons);
    }

    @GetMapping("/available/{eventId}")
    public ResponseEntity<?> checkAvailable(@PathVariable Long eventId, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        Map<String, Object> result = new HashMap<>();
        result.put("claimed", couponService.hasCouponForEvent(userId, eventId));
        return ResponseEntity.ok(result);
    }
}
