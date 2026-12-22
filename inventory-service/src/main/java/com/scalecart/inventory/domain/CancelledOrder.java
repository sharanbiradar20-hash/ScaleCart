package com.scalecart.inventory.domain;

import jakarta.persistence.*;
import java.time.Instant;

// Tombstone for orders whose payment already failed, so an out-of-order OrderCreated won't reserve stock later.
@Entity
@Table(name = "cancelled_orders")
public class CancelledOrder {
    @Id
    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected CancelledOrder() {}

    public CancelledOrder(Long orderId) {
        this.orderId = orderId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
