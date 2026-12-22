package com.scalecart.common.event;

import java.math.BigDecimal;
import java.util.List;
// Saga event contracts. Every event carries a unique eventId: consumers store it in processed_events, so a duplicate Kafka delivery is a no-op.
// NOTE: paymentToken here is the documented MOCK token (tok_success/tok_fail). Real card data must never be put in events.

public class Events {
    public record Item(Long productId, int quantity) {}
    public record OrderCreated(String eventId, Long orderId, Long userId, BigDecimal totalAmount, String paymentToken, List<Item> items) {}
    public record StockReserved(String eventId, Long orderId, Long userId, BigDecimal totalAmount, String paymentToken) {}
    public record StockRejected(String eventId, Long orderId, Long userId, String reason) {}
    public record PaymentSucceeded(String eventId, Long orderId, Long userId, BigDecimal amount) {}
    public record PaymentFailed(String eventId, Long orderId, Long userId, BigDecimal amount, String reason) {}
    public record OrderConfirmed(String eventId, Long orderId, Long userId) {}
    public record OrderCancelled(String eventId, Long orderId, Long userId, String reason) {}
    public static final String ORDER_CREATED = "order.created", STOCK_RESERVED = "stock.reserved", STOCK_REJECTED = "stock.rejected", PAYMENT_SUCCEEDED = "payment.succeeded", PAYMENT_FAILED = "payment.failed", ORDER_CONFIRMED = "order.confirmed", ORDER_CANCELLED = "order.cancelled";
}
