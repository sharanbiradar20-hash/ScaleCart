package com.scalecart.order.service;

import com.scalecart.common.error.ApiException;
import com.scalecart.common.event.*;
import com.scalecart.common.outbox.Outbox;
import com.scalecart.order.domain.*;
import com.scalecart.order.dto.OrderDtos.*;
import com.scalecart.order.port.ProductCatalogPort;
import com.scalecart.order.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

@Service
public class OrderService {
    private final CartRepository carts;
    private final OrderRepository orders;
    private final ProductCatalogPort catalog;
    private final OutboxRepository outbox;
    public OrderService(CartRepository carts, OrderRepository orders, ProductCatalogPort catalog, OutboxRepository outbox) {
        this.carts = carts;
        this.orders = orders;
        this.catalog = catalog;
        this.outbox = outbox;
    }
    // Saga start: order + OrderCreated outbox row + cart clear commit in ONE transaction. Stock/payment happen asynchronously;
    // the order stays PENDING until payment.succeeded / payment.failed / stock.rejected arrives.
    @Transactional public OrderResponse checkout(Long userId, CheckoutRequest r) {
        String token = r == null ? null : r.paymentToken();
        if (!"tok_success".equals(token) && !"tok_fail".equals(token)) throw ApiException.badRequest("Invalid payment token: use tok_success or tok_fail (mock gateway)");
        Cart cart = carts.findByUserId(userId).orElseThrow(() -> ApiException.badRequest("Cart is empty"));
        if (cart.getItems().isEmpty()) throw ApiException.badRequest("Cart is empty");
        var infos = catalog.getProducts(cart.getItems().stream().map(CartItem::getProductId).toList());
        BigDecimal total = BigDecimal.ZERO;
        Order order = new Order(userId, BigDecimal.ZERO);
        List<Events.Item> eventItems = new ArrayList<>();
        for (var ci : cart.getItems()) {
            var info = infos.get(ci.getProductId());
            if (info == null || !info.active()) throw ApiException.badRequest("Product is not available: " + ci.getProductId());
            total = total.add(info.price().multiply(BigDecimal.valueOf(ci.getQuantity())));
            order.getItems().add(new OrderItem(order, ci.getProductId(), info.name(), info.price(), ci.getQuantity()));
            eventItems.add(new Events.Item(ci.getProductId(), ci.getQuantity()));
        }
        order.setTotalAmount(total);
        Order saved = orders.save(order);
        cart.getItems().clear();
        carts.save(cart);
        String eventId = Outbox.newEventId();
        outbox.save(new OutboxEvent(eventId, Events.ORDER_CREATED, String.valueOf(saved.getId()), EventJson.write(new Events.OrderCreated(eventId, saved.getId(), userId, total, token, eventItems))));
        return toResponse(saved);
    }
    @Transactional(readOnly = true) public List<OrderResponse> listOrders(Long userId) {
        return orders.findByUserIdOrderByIdDesc(userId).stream().map(OrderService::toResponse).toList();
    }
    @Transactional(readOnly = true) public OrderResponse getOrder(Long userId, Long id) {
        return toResponse(orders.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Order not found: " + id)));
    }
    static OrderResponse toResponse(Order o) {
        return new OrderResponse(o.getId(), o.getStatus().name(), o.getTotalAmount(), o.getCreatedAt(), o.getItems().stream().map(i -> new OrderItemResponse(i.getProductId(), i.getProductName(), i.getUnitPrice(), i.getQuantity())).toList());
    }
}
