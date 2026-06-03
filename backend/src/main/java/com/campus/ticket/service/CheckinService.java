package com.campus.ticket.service;

import com.campus.ticket.dto.CheckinStatsDTO;
import com.campus.ticket.dto.OrderCacheDTO;
import com.campus.ticket.entity.CheckinRecord;
import com.campus.ticket.entity.Order;
import com.campus.ticket.entity.TicketType;
import com.campus.ticket.repository.CheckinRecordRepository;
import com.campus.ticket.repository.OrderRepository;
import com.campus.ticket.repository.TicketTypeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CheckinService {
    private static final Logger log = LoggerFactory.getLogger(CheckinService.class);

    private final CheckinRecordRepository checkinRecordRepository;
    private final OrderRepository orderRepository;
    private final TicketTypeRepository ticketTypeRepository;
    private final CheckinCacheService cacheService;
    private final MessageReliabilityService reliabilityService;
    private final AuditService auditService;

    public CheckinService(CheckinRecordRepository checkinRecordRepository,
                          OrderRepository orderRepository,
                          TicketTypeRepository ticketTypeRepository,
                          CheckinCacheService cacheService,
                          MessageReliabilityService reliabilityService,
                          AuditService auditService) {
        this.checkinRecordRepository = checkinRecordRepository;
        this.orderRepository = orderRepository;
        this.ticketTypeRepository = ticketTypeRepository;
        this.cacheService = cacheService;
        this.reliabilityService = reliabilityService;
        this.auditService = auditService;
    }

    @Transactional
    public CheckinRecord checkin(String orderNo) {
        if (cacheService.isInvalidated(orderNo)) {
            throw new RuntimeException("该票已作废（已转让），无法签到");
        }

        if (!cacheService.isCacheAvailable()) {
            Order dbOrder = orderRepository.findByOrderNo(orderNo).orElse(null);
            if (dbOrder != null && "TRANSFERRED".equals(dbOrder.getStatus())) {
                throw new RuntimeException("该票已作废（已转让），无法签到");
            }
        }

        if (cacheService.isAlreadyCheckedIn(orderNo)) {
            throw new RuntimeException("该票已签到，请勿重复签到");
        }

        if (!cacheService.tryAcquireLock(orderNo)) {
            throw new RuntimeException("该票正在处理中，请稍后再试");
        }

        try {
            Order order;

            if (cacheService.isCacheAvailable()) {
                OrderCacheDTO cached = cacheService.getOrderCache(orderNo);
                if (cached != null) {
                    if (!"PAID".equals(cached.getStatus())) {
                        throw new RuntimeException("订单状态异常，无法签到，当前状态: " + cached.getStatus());
                    }
                    order = orderRepository.findById(cached.getOrderId()).orElse(null);
                    if (order == null) {
                        throw new RuntimeException("订单不存在: " + orderNo);
                    }
                    if ("TRANSFERRED".equals(order.getStatus())) {
                        cacheService.markInvalidated(orderNo);
                        throw new RuntimeException("该票已作废（已转让），无法签到");
                    }
                    if (!"PAID".equals(order.getStatus())) {
                        throw new RuntimeException("订单状态异常，无法签到，当前状态: " + order.getStatus());
                    }
                    Optional<CheckinRecord> existing = checkinRecordRepository.findByOrderId(cached.getOrderId());
                    if (existing.isPresent()) {
                        cacheService.markCheckedIn(orderNo);
                        throw new RuntimeException("该票已签到，签到时间: " + existing.get().getCheckinTime());
                    }
                } else {
                    order = queryOrderFromDb(orderNo);
                }
            } else {
                log.info("Cache unavailable, using DB mode for order: {}", orderNo);
                if (!cacheService.allowDbFallback()) {
                    throw new RuntimeException("系统繁忙，请稍后再试");
                }
                order = queryOrderFromDb(orderNo);
            }

            CheckinRecord record = new CheckinRecord();
            record.setOrderId(order.getId());
            record.setCheckinTime(LocalDateTime.now());

            try {
                record = checkinRecordRepository.save(record);
            } catch (DataIntegrityViolationException e) {
                throw new RuntimeException("该票已签到，请勿重复签到");
            }

            cacheService.markCheckedIn(orderNo);

            auditService.logCheckin(order.getUserId(), order.getId(), orderNo);

            pushStatsUpdate(order.getTicketTypeId());

            return record;
        } finally {
            cacheService.releaseLock(orderNo);
        }
    }

    private Order queryOrderFromDb(String orderNo) {
        Order order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new RuntimeException("订单不存在: " + orderNo));
        if ("TRANSFERRED".equals(order.getStatus())) {
            cacheService.markInvalidated(orderNo);
            throw new RuntimeException("该票已作废（已转让），无法签到");
        }
        if (!"PAID".equals(order.getStatus())) {
            throw new RuntimeException("订单未支付，无法签到");
        }
        Optional<CheckinRecord> existing = checkinRecordRepository.findByOrderId(order.getId());
        if (existing.isPresent()) {
            cacheService.markCheckedIn(orderNo);
            throw new RuntimeException("该票已签到，签到时间: " + existing.get().getCheckinTime());
        }
        TicketType ticketType = ticketTypeRepository.findById(order.getTicketTypeId()).orElse(null);
        Long eventId = ticketType != null ? ticketType.getEventId() : null;
        cacheService.cacheOrderInfo(orderNo, new OrderCacheDTO(
                order.getId(), order.getUserId(), order.getTicketTypeId(), eventId, order.getStatus()));
        return order;
    }

    public CheckinStatsDTO getCheckinStats(Long eventId) {
        return getCheckinStats(eventId, null, null);
    }

    public CheckinStatsDTO getCheckinStats(Long eventId, LocalDateTime startTime, LocalDateTime endTime) {
        List<TicketType> ticketTypes = ticketTypeRepository.findByEventId(eventId);
        if (ticketTypes.isEmpty()) {
            return new CheckinStatsDTO(eventId, 0, 0);
        }

        List<Long> ticketTypeIds = ticketTypes.stream()
                .map(TicketType::getId)
                .collect(Collectors.toList());

        List<Order> paidOrders = orderRepository.findByTicketTypeIdInAndStatus(ticketTypeIds, "PAID");
        int totalTickets = paidOrders.size();

        if (totalTickets == 0) {
            return new CheckinStatsDTO(eventId, 0, 0);
        }

        List<Long> orderIds = paidOrders.stream()
                .map(Order::getId)
                .collect(Collectors.toList());

        long checkedIn;
        if (startTime != null && endTime != null) {
            checkedIn = checkinRecordRepository.countByOrderIdInAndCheckinTimeBetween(orderIds, startTime, endTime);
        } else {
            checkedIn = checkinRecordRepository.countByOrderIdIn(orderIds);
        }

        return new CheckinStatsDTO(eventId, totalTickets, (int) checkedIn);
    }

    private void pushStatsUpdate(Long ticketTypeId) {
        try {
            TicketType ticketType = ticketTypeRepository.findById(ticketTypeId).orElse(null);
            if (ticketType == null) return;
            Long eventId = ticketType.getEventId();
            CheckinStatsDTO stats = getCheckinStats(eventId);
            reliabilityService.sendWithAck("/topic/checkin-stats/" + eventId, stats);
        } catch (Exception e) {
            log.warn("Failed to push WebSocket stats update: {}", e.getMessage());
        }
    }
}
