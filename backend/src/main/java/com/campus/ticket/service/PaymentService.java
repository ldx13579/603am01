package com.campus.ticket.service;

import com.campus.ticket.entity.Order;
import com.campus.ticket.entity.Event;
import com.campus.ticket.entity.TicketType;
import com.campus.ticket.dto.OrderCacheDTO;
import com.campus.ticket.repository.OrderRepository;
import com.campus.ticket.repository.TicketTypeRepository;
import com.campus.ticket.repository.EventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class PaymentService {
    private final OrderRepository orderRepository;
    private final QrCodeService qrCodeService;
    private final EmailService emailService;
    private final TicketTypeRepository ticketTypeRepository;
    private final EventRepository eventRepository;
    private final CheckinCacheService checkinCacheService;
    private final AuditService auditService;

    public PaymentService(OrderRepository orderRepository, QrCodeService qrCodeService,
                          EmailService emailService, TicketTypeRepository ticketTypeRepository,
                          EventRepository eventRepository, CheckinCacheService checkinCacheService,
                          AuditService auditService) {
        this.orderRepository = orderRepository;
        this.qrCodeService = qrCodeService;
        this.emailService = emailService;
        this.ticketTypeRepository = ticketTypeRepository;
        this.eventRepository = eventRepository;
        this.checkinCacheService = checkinCacheService;
        this.auditService = auditService;
    }

    @Transactional
    public Order simulatePay(String orderNo, Long userId) {
        Order order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new RuntimeException("订单不存在"));

        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("无权支付他人订单");
        }

        if ("PAID".equals(order.getStatus())) {
            throw new RuntimeException("订单已支付，请勿重复操作");
        }
        if (!"PENDING".equals(order.getStatus())) {
            throw new RuntimeException("订单状态异常，无法支付，当前状态: " + order.getStatus());
        }

        order.setStatus("PAID");
        order.setPaidAt(LocalDateTime.now());

        String qrCode = qrCodeService.generateQrCode(order.getOrderNo());
        order.setQrCode(qrCode);

        orderRepository.save(order);

        TicketType ticketType = ticketTypeRepository.findById(order.getTicketTypeId()).orElse(null);
        Long eventId = ticketType != null ? ticketType.getEventId() : null;
        checkinCacheService.cacheOrderInfo(order.getOrderNo(),
                new OrderCacheDTO(order.getId(), order.getUserId(), order.getTicketTypeId(), eventId, "PAID"));

        Event event = null;
        if (ticketType != null) {
            event = eventRepository.findById(ticketType.getEventId()).orElse(null);
        }
        emailService.sendPaymentSuccessEmail(order, event, ticketType);

        auditService.logPayment(userId, order.getId(), order.getOrderNo(), order.getTotalAmount().toString());

        return order;
    }
}
