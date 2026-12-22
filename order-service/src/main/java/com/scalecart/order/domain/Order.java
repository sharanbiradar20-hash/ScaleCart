package com.scalecart.order.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "orders")
public class Order {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private OrderStatus status;
    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2) private BigDecimal totalAmount;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true) private List<OrderItem> items = new ArrayList<>();
    protected Order() {}
    public Order(Long userId, BigDecimal totalAmount) {
        this.userId = userId;
        this.totalAmount = totalAmount;
        this.status = OrderStatus.PENDING;
    }
    public void setId(Long id) {
        this.id = id;
    }
    public Long getId() {
        return id;
    }
    public Long getUserId() {
        return userId;
    }
    public OrderStatus getStatus() {
        return status;
    }
    public void setStatus(OrderStatus s) {
        this.status = s;
    }
    public void setTotalAmount(BigDecimal v) {
        this.totalAmount = v;
    }
    public BigDecimal getTotalAmount() {
        return totalAmount;
    }
    public Instant getCreatedAt() {
        return createdAt;
    }
    public List<OrderItem> getItems() {
        return items;
    }
}
