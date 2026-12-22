package com.scalecart.inventory.domain;

import jakarta.persistence.*;
import java.time.Instant;
// One reservation per (order, product). The unique constraint is the idempotency key: reserving twice for the same order can never decrement stock twice.

@Entity
@Table(name = "stock_reservations", uniqueConstraints = @UniqueConstraint(columnNames = {"order_id", "product_id"}))
public class StockReservation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "order_id", nullable = false) private Long orderId;
    @Column(name = "product_id", nullable = false) private Long productId;
    @Column(nullable = false) private int quantity;
    @Column(nullable = false) private String status;
    // RESERVED or RELEASED
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();
    protected StockReservation() {}
    public StockReservation(Long orderId, Long productId, int quantity) {
        this.orderId = orderId;
        this.productId = productId;
        this.quantity = quantity;
        this.status = "RESERVED";
    }
    public Long getId() {
        return id;
    }
    public Long getOrderId() {
        return orderId;
    }
    public Long getProductId() {
        return productId;
    }
    public int getQuantity() {
        return quantity;
    }
    public String getStatus() {
        return status;
    }
    public void setStatus(String s) {
        this.status = s;
    }
}
