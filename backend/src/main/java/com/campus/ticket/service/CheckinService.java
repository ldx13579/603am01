package com.campus.ticket.service;

import com.campus.ticket.entity.CheckinRecord;
import com.campus.ticket.entity.Order;
import com.campus.ticket.repository.CheckinRecordRepository;
import com.campus.ticket.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class CheckinService {
    private final CheckinRecordRepository checkinRecordRepository;
    private final OrderRepository orderRepository;

    public CheckinService(CheckinRecordRepository checkinRecordRepository, OrderRepository orderRepository) {
        this.checkinRecordRepository = checkinRecordRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public CheckinRecord checkin(String orderNo) {
        Order order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new RuntimeException("订单不存在: " + orderNo));

        if (!"PAID".equals(order.getStatus())) {
            throw new RuntimeException("订单未支付，无法签到");
        }

        Optional<CheckinRecord> existing = checkinRecordRepository.findByOrderId(order.getId());
        if (existing.isPresent()) {
            throw new RuntimeException("该票已签到，签到时间: " + existing.get().getCheckinTime());
        }

        CheckinRecord record = new CheckinRecord();
        record.setOrderId(order.getId());
        record.setCheckinTime(LocalDateTime.now());
        return checkinRecordRepository.save(record);
    }
}
