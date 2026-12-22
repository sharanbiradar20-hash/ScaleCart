package com.scalecart.inventory.controller;

import com.scalecart.inventory.service.InventoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/internal/inventory")
public class InternalInventoryController {
    private final InventoryService s;
    public InternalInventoryController(InventoryService s) {
        this.s = s;
    }
    public record ReserveRequest(@NotNull Long orderId, @NotNull Long productId, @Min(1) int quantity) {}
    public record ReleaseRequest(@NotNull Long orderId, @NotNull Long productId) {}
    @PostMapping("/reserve") public Map<String, Object> reserve(@Valid @RequestBody ReserveRequest r) {
        return Map.of("reserved", s.reserve(r.orderId(), r.productId(), r.quantity()));
    }
    @PostMapping("/release") public Map<String, Object> release(@Valid @RequestBody ReleaseRequest r) {
        s.release(r.orderId(), r.productId());
        return Map.of("released", true);
    }
}
