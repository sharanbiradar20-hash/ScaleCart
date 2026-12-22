package com.scalecart.payment.service;

import com.scalecart.common.error.ApiException;
import com.scalecart.payment.domain.Payment;
import com.scalecart.payment.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
// Mock payment gateway. Documented test rule: token "tok_success" succeeds, "tok_fail" fails, anything else is a 400. No real money moves.

@Service
public class PaymentService {
    private final PaymentRepository repo;
    public PaymentService(PaymentRepository repo) {
        this.repo = repo;
    }
    @Transactional public Payment charge(Long orderId, BigDecimal amount, String paymentToken) {
        var existing = repo.findByOrderId(orderId);
        if (existing.isPresent()) return existing.get();
        if (!"tok_success".equals(paymentToken) && !"tok_fail".equals(paymentToken)) throw ApiException.badRequest("Invalid payment token: use tok_success or tok_fail (mock gateway)");
        return repo.save(new Payment(orderId, amount, "tok_success".equals(paymentToken) ? "SUCCEEDED" : "FAILED"));
    }
    @Transactional(readOnly = true) public Payment getByOrder(Long orderId) {
        return repo.findByOrderId(orderId).orElseThrow(() -> ApiException.notFound("Payment not found for order: " + orderId));
    }
}
