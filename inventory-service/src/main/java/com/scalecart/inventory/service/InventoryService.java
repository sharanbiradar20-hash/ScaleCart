package com.scalecart.inventory.service;

import com.scalecart.common.error.ApiException;
import com.scalecart.inventory.domain.*;
import com.scalecart.inventory.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {
    private final StockItemRepository stock;
    private final StockReservationRepository reservations;
    public InventoryService(StockItemRepository stock, StockReservationRepository reservations) {
        this.stock = stock;
        this.reservations = reservations;
    }
    @Transactional public int setStock(Long productId, int quantity) {
        if (quantity<0) throw ApiException.badRequest("Quantity cannot be negative");
        var item = stock.findById(productId).orElseGet(() -> new StockItem(productId, 0));
        item.setAvailableQuantity(quantity);
        return stock.save(item).getAvailableQuantity();
    }
    @Transactional(readOnly = true) public int getStock(Long productId) {
        return stock.findById(productId).map(StockItem::getAvailableQuantity).orElse(0);
    }
    // Reserve is idempotent per order: a duplicate call returns the existing reservation without touching stock again.
    @Transactional public boolean reserve(Long orderId, Long productId, int quantity) {
        var existing = reservations.findByOrderIdAndProductId(orderId, productId);
        if (existing.isPresent()) return "RESERVED".equals(existing.get().getStatus());
        if (stock.tryDecrement(productId, quantity) == 0) return false;
        reservations.save(new StockReservation(orderId, productId, quantity));
        return true;
    }
    // Release is idempotent too: releasing an already-released reservation does nothing.
    @Transactional public void release(Long orderId, Long productId) {
        reservations.findByOrderIdAndProductId(orderId, productId).ifPresent(r -> {if ("RESERVED".equals(r.getStatus())) {stock.increment(productId, r.getQuantity());r.setStatus("RELEASED");reservations.save(r);}});
    }
    @Transactional public void releaseOrder(Long orderId) {
        reservations.findByOrderId(orderId).forEach(r -> release(orderId, r.getProductId()));
    }
}
