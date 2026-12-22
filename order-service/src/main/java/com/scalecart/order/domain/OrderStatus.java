package com.scalecart.order.domain;

// PENDING = created, waiting for stock+payment (Phase 4/6). CONFIRMED = paid. CANCELLED = stock rejected or payment failed.
public enum OrderStatus {
    PENDING, CONFIRMED, CANCELLED
}
