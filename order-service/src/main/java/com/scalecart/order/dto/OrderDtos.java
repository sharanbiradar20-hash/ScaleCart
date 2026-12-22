package com.scalecart.order.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class OrderDtos {
    public record AddItemRequest(@NotNull Long productId, @Min(1) @Max(100) int quantity) {}
    public record UpdateItemRequest(@Min(1) @Max(100) int quantity) {}
    public record CartItemResponse(Long productId, String productName, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {}
    public record CartResponse(Long id, List<CartItemResponse> items, BigDecimal totalAmount) {}
    public record CheckoutRequest(String paymentToken) {}
    public record OrderItemResponse(Long productId, String productName, BigDecimal unitPrice, int quantity) {}
    public record OrderResponse(Long id, String status, BigDecimal totalAmount, Instant createdAt, List<OrderItemResponse> items) {}
}
