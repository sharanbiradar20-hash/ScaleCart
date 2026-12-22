package com.scalecart.inventory.controller;

import com.scalecart.inventory.service.InventoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {
    private final InventoryService s;
    public InventoryController(InventoryService s) {
        this.s = s;
    }
    public record SetStockRequest(@Min(0) int quantity) {}
    @PutMapping("/{productId}") @PreAuthorize("hasRole('ADMIN')") public Map<String, Object> set(@PathVariable Long productId, @Valid @RequestBody SetStockRequest r) {
        return Map.of("productId", productId, "availableQuantity", s.setStock(productId, r.quantity()));
    }
    @GetMapping("/{productId}") public Map<String, Object> get(@PathVariable Long productId) {
        return Map.of("productId", productId, "availableQuantity", s.getStock(productId));
    }
}
