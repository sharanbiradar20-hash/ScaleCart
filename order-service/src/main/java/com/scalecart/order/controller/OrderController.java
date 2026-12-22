package com.scalecart.order.controller;

import com.scalecart.common.security.SecurityUtils;
import com.scalecart.order.dto.OrderDtos.*;
import com.scalecart.order.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService s;
    public OrderController(OrderService s) {
        this.s = s;
    }
    @PostMapping("/checkout") @ResponseStatus(HttpStatus.CREATED) public OrderResponse checkout(@RequestBody(required = false) CheckoutRequest r) {
        return s.checkout(SecurityUtils.currentUser().userId(), r == null ? new CheckoutRequest(null) : r);
    }
    @GetMapping public List<OrderResponse> list() {
        return s.listOrders(SecurityUtils.currentUser().userId());
    }
    @GetMapping("/{id}") public OrderResponse get(@PathVariable Long id) {
        return s.getOrder(SecurityUtils.currentUser().userId(), id);
    }
}
