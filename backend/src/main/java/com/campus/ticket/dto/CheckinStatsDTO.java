package com.campus.ticket.dto;

import java.io.Serializable;

public class CheckinStatsDTO implements Serializable {
    private Long eventId;
    private int totalTickets;
    private int checkedInCount;
    private int notCheckedInCount;
    private long messageId;
    private long timestamp;

    public CheckinStatsDTO() {}

    public CheckinStatsDTO(Long eventId, int totalTickets, int checkedInCount) {
        this.eventId = eventId;
        this.totalTickets = totalTickets;
        this.checkedInCount = checkedInCount;
        this.notCheckedInCount = totalTickets - checkedInCount;
        this.messageId = System.nanoTime();
        this.timestamp = System.currentTimeMillis();
    }

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }
    public int getTotalTickets() { return totalTickets; }
    public void setTotalTickets(int totalTickets) { this.totalTickets = totalTickets; }
    public int getCheckedInCount() { return checkedInCount; }
    public void setCheckedInCount(int checkedInCount) { this.checkedInCount = checkedInCount; }
    public int getNotCheckedInCount() { return notCheckedInCount; }
    public void setNotCheckedInCount(int notCheckedInCount) { this.notCheckedInCount = notCheckedInCount; }
    public long getMessageId() { return messageId; }
    public void setMessageId(long messageId) { this.messageId = messageId; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
