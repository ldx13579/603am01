package com.campus.ticket.service;

import com.campus.ticket.entity.Order;
import com.campus.ticket.entity.TicketType;
import com.campus.ticket.repository.OrderRepository;
import com.campus.ticket.repository.TicketTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class OrderService {
    private final OrderRepository orderRepository;
    private final TicketTypeRepository ticketTypeRepository;

    public OrderService(OrderRepository orderRepository, TicketTypeRepository ticketTypeRepository) {
        this.orderRepository = orderRepository;
        this.ticketTypeRepository = ticketTypeRepository;
    }

    @Transactional
    public Order createOrder(Long userId, Long ticketTypeId, Integer quantity) {
        TicketType ticketType = ticketTypeRepository.findByIdWithLock(ticketTypeId)
                .orElseThrow(() -> new RuntimeException("票种不存在"));

        if (ticketType.getStock() < quantity) {
            throw new RuntimeException("库存不足，剩余: " + ticketType.getStock());
        }

        ticketType.setStock(ticketType.getStock() - quantity);
        ticketTypeRepository.save(ticketType);

        Order order = new Order();
        order.setOrderNo(UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
        order.setUserId(userId);
        order.setTicketTypeId(ticketTypeId);
        order.setQuantity(quantity);
        order.setTotalAmount(ticketType.getPrice().multiply(BigDecimal.valueOf(quantity)));
        order.setStatus("PENDING");
        order.setCreatedAt(LocalDateTime.now());

        return orderRepository.save(order);
    }

    public List<Order> getOrdersByUser(Long userId) {
        return orderRepository.findByUserId(userId);
    }

    public Optional<Order> getOrderByNo(String orderNo) {
        return orderRepository.findByOrderNo(orderNo);
    }

    public Optional<Order> getOrderById(Long id) {
        return orderRepository.findById(id);
    }

    @Transactional
    public void cancelOrder(String orderNo, Long userId) {
        Order order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new RuntimeException("订单不存在"));

        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("无权取消他人订单");
        }
        if (!"PENDING".equals(order.getStatus())) {
            throw new RuntimeException("只能取消待支付订单，当前状态: " + order.getStatus());
        }

        order.setStatus("CANCELLED");
        orderRepository.save(order);

        TicketType ticketType = ticketTypeRepository.findByIdWithLock(order.getTicketTypeId())
                .orElse(null);
        if (ticketType != null) {
            ticketType.setStock(ticketType.getStock() + order.getQuantity());
            ticketTypeRepository.save(ticketType);
        }
    }

    @Transactional
    public void cancelTimeoutOrders() {
        LocalDateTime expireTime = LocalDateTime.now().minusMinutes(2);
        List<Order> expiredOrders = orderRepository.findByStatusAndCreatedAtBefore("PENDING", expireTime);

        for (Order order : expiredOrders) {
            order.setStatus("TIMEOUT");
            orderRepository.save(order);

            TicketType ticketType = ticketTypeRepository.findByIdWithLock(order.getTicketTypeId())
                    .orElse(null);
            if (ticketType != null) {
                ticketType.setStock(ticketType.getStock() + order.getQuantity());
                ticketTypeRepository.save(ticketType);
            }
        }

        if (!expiredOrders.isEmpty()) {
            System.out.println("[订单超时] 已取消 " + expiredOrders.size() + " 个超时订单并恢复库存");
        }
    }
}
