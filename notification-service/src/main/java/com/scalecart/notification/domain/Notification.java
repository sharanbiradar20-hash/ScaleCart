package com.scalecart.notification.domain;

import jakarta.persistence.*;
import java.time.Instant;
// A logged notification (no real email/SMS per PRD). One row per order status change.

@Entity
@Table(name = "notifications")
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "order_id", nullable = false) private Long orderId;
    @Column(nullable = false) private String type;
    @Column(nullable = false, length = 1000) private String message;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();
    protected Notification() {}
    public Notification(Long userId, Long orderId, String type, String message) {
        this.userId = userId;
        this.orderId = orderId;
        this.type = type;
        this.message = message;
    }
    public Long getId() {
        return id;
    }
    public Long getUserId() {
        return userId;
    }
    public Long getOrderId() {
        return orderId;
    }
    public String getType() {
        return type;
    }
    public String getMessage() {
        return message;
    }
    public Instant getCreatedAt() {
        return createdAt;
    }
}
