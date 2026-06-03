package com.campus.ticket.dto;

import java.io.Serializable;

public class OrderCacheDTO implements Serializable {
    private Long orderId;
    private Long userId;
    private Long ticketTypeId;
    private Long eventId;
    private String status;

    public OrderCacheDTO() {}

    public OrderCacheDTO(Long orderId, Long userId, Long ticketTypeId, Long eventId, String status) {
        this.orderId = orderId;
        this.userId = userId;
        this.ticketTypeId = ticketTypeId;
        this.eventId = eventId;
        this.status = status;
    }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getTicketTypeId() { return ticketTypeId; }
    public void setTicketTypeId(Long ticketTypeId) { this.ticketTypeId = ticketTypeId; }
    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
