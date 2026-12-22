package com.scalecart.payment.controller;

import com.scalecart.payment.controller.PaymentController.ChargeRequest;
import com.scalecart.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/internal/payments")
public class InternalPaymentController {
    private final PaymentService s;

    public InternalPaymentController(PaymentService s) {
        this.s = s;
    }

    @PostMapping("/charge")
    public Map<String, Object> charge(@Valid @RequestBody ChargeRequest r) {
        var p = s.charge(r.orderId(), r.userId(), r.amount(), r.paymentToken());
        return Map.of("id", p.getId(), "orderId", p.getOrderId(), "amount", p.getAmount(), "status", p.getStatus());
    }
}
