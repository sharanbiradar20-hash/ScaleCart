package com.scalecart.inventory.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "stock_items")
public class StockItem {
    @Id @Column(name = "product_id") private Long productId;
    @Column(name = "available_quantity", nullable = false) private int availableQuantity;
    protected StockItem() {}
    public StockItem(Long productId, int availableQuantity) {
        this.productId = productId;
        this.availableQuantity = availableQuantity;
    }
    public Long getProductId() {
        return productId;
    }
    public int getAvailableQuantity() {
        return availableQuantity;
    }
    public void setAvailableQuantity(int q) {
        this.availableQuantity = q;
    }
}
