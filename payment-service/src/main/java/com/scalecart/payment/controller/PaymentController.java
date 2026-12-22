package com.scalecart.payment.controller;

import com.scalecart.common.security.SecurityUtils;
import com.scalecart.payment.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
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

    public record ChargeRequest(
        @NotNull Long orderId,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotBlank String paymentToken,
        Long userId
    ) {
        public ChargeRequest(Long orderId, BigDecimal amount, String paymentToken) {
            this(orderId, amount, paymentToken, null);
        }
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> charge(@Valid @RequestBody ChargeRequest r) {
        var p = s.charge(r.orderId(), r.userId(), r.amount(), r.paymentToken());
        return Map.of("id", p.getId(), "orderId", p.getOrderId(), "amount", p.getAmount(), "status", p.getStatus());
    }

    @GetMapping("/order/{orderId}")
    public Map<String, Object> get(@PathVariable Long orderId) {
        var p = s.getByOrderForCaller(orderId, SecurityUtils.currentUser());
        return Map.of("id", p.getId(), "orderId", p.getOrderId(), "amount", p.getAmount(), "status", p.getStatus());
    }
}
