package com.campus.ticket.controller;

import com.campus.ticket.entity.Order;
import com.campus.ticket.service.BlacklistService;
import com.campus.ticket.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;
    private final BlacklistService blacklistService;

    public OrderController(OrderService orderService, BlacklistService blacklistService) {
        this.orderService = orderService;
        this.blacklistService = blacklistService;
    }

    @PostMapping
    public ResponseEntity<?> createOrder(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        try {
            Long currentUserId = (Long) request.getAttribute("currentUserId");
            if (blacklistService.isBlacklisted(currentUserId)) {
                return ResponseEntity.status(403).body("您已被限制购票，请先完成验证");
            }
            Long ticketTypeId = Long.valueOf(body.get("ticketTypeId").toString());
            Integer quantity = Integer.valueOf(body.get("quantity").toString());
            Order order = orderService.createOrder(currentUserId, ticketTypeId, quantity);
            return ResponseEntity.ok(order);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/my")
    public List<Order> getMyOrders(HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        return orderService.getOrdersByUser(currentUserId);
    }

    @GetMapping("/{orderNo}")
    public ResponseEntity<?> getOrder(@PathVariable String orderNo, HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        Optional<Order> orderOpt = orderService.getOrderByNo(orderNo);
        if (!orderOpt.isPresent()) {
            return ResponseEntity.notFound().build();
        }
        Order order = orderOpt.get();
        if (!order.getUserId().equals(currentUserId)) {
            return ResponseEntity.status(403).body("无权查看他人订单");
        }
        return ResponseEntity.ok(order);
    }

    @PutMapping("/{orderNo}/cancel")
    public ResponseEntity<?> cancelOrder(@PathVariable String orderNo, HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        try {
            orderService.cancelOrder(orderNo, currentUserId);
            return ResponseEntity.ok("订单已取消");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
