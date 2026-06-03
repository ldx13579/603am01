package com.campus.ticket.entity;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "cancel_records")
public class CancelRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private LocalDateTime cancelledAt;

    public CancelRecord() {}

    public CancelRecord(Long userId, LocalDateTime cancelledAt) {
        this.userId = userId;
        this.cancelledAt = cancelledAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }
}
