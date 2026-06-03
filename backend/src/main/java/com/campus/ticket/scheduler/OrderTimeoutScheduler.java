package com.campus.ticket.scheduler;

import com.campus.ticket.service.OrderService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderTimeoutScheduler {
    private final OrderService orderService;

    public OrderTimeoutScheduler(OrderService orderService) {
        this.orderService = orderService;
    }

    @Scheduled(fixedRate = 30000)
    public void cancelTimeoutOrders() {
        orderService.cancelTimeoutOrders();
    }
}
