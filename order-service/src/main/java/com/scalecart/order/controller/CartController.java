package com.scalecart.order.controller;

import com.scalecart.common.security.SecurityUtils;
import com.scalecart.order.dto.OrderDtos.*;
import com.scalecart.order.service.CartService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {
    private final CartService s;
    public CartController(CartService s) {
        this.s = s;
    }
    @GetMapping public CartResponse get() {
        return s.getCart(SecurityUtils.currentUser().userId());
    }
    @PostMapping("/items") public CartResponse add(@Valid @RequestBody AddItemRequest r) {
        return s.addItem(SecurityUtils.currentUser().userId(), r);
    }
    @PutMapping("/items/{productId}") public CartResponse update(@PathVariable Long productId, @Valid @RequestBody UpdateItemRequest r) {
        return s.updateItem(SecurityUtils.currentUser().userId(), productId, r.quantity());
    }
    @DeleteMapping("/items/{productId}") public CartResponse remove(@PathVariable Long productId) {
        return s.removeItem(SecurityUtils.currentUser().userId(), productId);
    }
}
