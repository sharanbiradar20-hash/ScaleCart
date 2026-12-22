package com.scalecart.product.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
// A catalog product. Stock lives in inventory-service (Phase 4), not here: product owns what it is and its price, inventory owns how many are left. That boundary is what later lets the services split cleanly.

@Entity
@Table(name = "products")
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private String name;
    @Column(length = 2000) private String description;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal price;
    @Column(nullable = false) private String category;
    @Column(nullable = false) private boolean active = true;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();
    protected Product() {}
    public Product(String name, String description, BigDecimal price, String category) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.category = category;
    }
    public void update(String name, String description, BigDecimal price, String category, boolean active) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.category = category;
        this.active = active;
    }
    public Long getId() {
        return id;
    }
    public String getName() {
        return name;
    }
    public String getDescription() {
        return description;
    }
    public BigDecimal getPrice() {
        return price;
    }
    public String getCategory() {
        return category;
    }
    public boolean isActive() {
        return active;
    }
    public Instant getCreatedAt() {
        return createdAt;
    }
}
