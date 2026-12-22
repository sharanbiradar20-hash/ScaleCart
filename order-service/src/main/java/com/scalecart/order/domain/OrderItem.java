package com.scalecart.order.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
// Price and name are snapshotted at checkout: later product price changes must never rewrite an existing order.

@Entity
@Table(name = "order_items")
public class OrderItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "order_id") private Order order;
    @Column(name = "product_id", nullable = false) private Long productId;
    @Column(name = "product_name", nullable = false) private String productName;
    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2) private BigDecimal unitPrice;
    @Column(nullable = false) private int quantity;
    protected OrderItem() {}
    public OrderItem(Order order, Long productId, String productName, BigDecimal unitPrice, int quantity) {
        this.order = order;
        this.productId = productId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }
    public Long getId() {
        return id;
    }
    public Order getOrder() {
        return order;
    }
    public Long getProductId() {
        return productId;
    }
    public String getProductName() {
        return productName;
    }
    public BigDecimal getUnitPrice() {
        return unitPrice;
    }
    public int getQuantity() {
        return quantity;
    }
}
