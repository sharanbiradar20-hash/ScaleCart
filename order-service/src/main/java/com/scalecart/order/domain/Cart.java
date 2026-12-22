package com.scalecart.order.domain;

import jakarta.persistence.*;
import java.util.*;

@Entity
@Table(name = "carts")
public class Cart {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false, unique = true) private Long userId;
    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true) private List<CartItem> items = new ArrayList<>();
    protected Cart() {}
    public Cart(Long userId) {
        this.userId = userId;
    }
    public Long getId() {
        return id;
    }
    public Long getUserId() {
        return userId;
    }
    public List<CartItem> getItems() {
        return items;
    }
}
