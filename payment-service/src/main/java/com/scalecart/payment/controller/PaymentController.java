package com.scalecart.payment.controller;

import com.scalecart.payment.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService s;
    public PaymentController(PaymentService s) {
        this.s = s;
    }
    public record ChargeRequest(@NotNull Long orderId, @NotNull @DecimalMin("0.01") BigDecimal amount, @NotBlank String paymentToken) {}
    @PostMapping public Map<String, Object> charge(@Valid @RequestBody ChargeRequest r) {
        var p = s.charge(r.orderId(), r.amount(), r.paymentToken());
        return Map.of("id", p.getId(), "orderId", p.getOrderId(), "amount", p.getAmount(), "status", p.getStatus());
    }
    @GetMapping("/order/{orderId}") public Map<String, Object> get(@PathVariable Long orderId) {
        var p = s.getByOrder(orderId);
        return Map.of("id", p.getId(), "orderId", p.getOrderId(), "amount", p.getAmount(), "status", p.getStatus());
    }
}
