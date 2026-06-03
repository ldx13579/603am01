package com.campus.ticket.controller;

import com.campus.ticket.entity.Order;
import com.campus.ticket.entity.TransferListing;
import com.campus.ticket.service.BlacklistService;
import com.campus.ticket.service.TransferService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/transfer")
public class TransferController {
    private final TransferService transferService;
    private final BlacklistService blacklistService;

    public TransferController(TransferService transferService, BlacklistService blacklistService) {
        this.transferService = transferService;
        this.blacklistService = blacklistService;
    }

    @PostMapping("/list")
    public ResponseEntity<?> createListing(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        try {
            Long currentUserId = (Long) request.getAttribute("currentUserId");
            Long orderId = Long.valueOf(body.get("orderId").toString());
            BigDecimal askingPrice = new BigDecimal(body.get("askingPrice").toString());
            TransferListing listing = transferService.createListing(currentUserId, orderId, askingPrice);
            return ResponseEntity.ok(listing);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/market")
    public List<TransferListing> getMarket() {
        return transferService.getActiveListings();
    }

    @GetMapping("/my")
    public List<TransferListing> getMyListings(HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        return transferService.getMyListings(currentUserId);
    }

    @PostMapping("/buy/{listingId}")
    public ResponseEntity<?> buyListing(@PathVariable Long listingId, HttpServletRequest request) {
        try {
            Long currentUserId = (Long) request.getAttribute("currentUserId");
            if (blacklistService.isBlacklisted(currentUserId)) {
                return ResponseEntity.status(403).body("您已被限制购票，请先完成验证");
            }
            Order newOrder = transferService.purchaseListing(currentUserId, listingId);
            return ResponseEntity.ok(newOrder);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PutMapping("/{listingId}/cancel")
    public ResponseEntity<?> cancelListing(@PathVariable Long listingId, HttpServletRequest request) {
        try {
            Long currentUserId = (Long) request.getAttribute("currentUserId");
            transferService.cancelListing(currentUserId, listingId);
            return ResponseEntity.ok("挂单已取消");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
