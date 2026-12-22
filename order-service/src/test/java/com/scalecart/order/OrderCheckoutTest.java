package com.scalecart.order;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import com.scalecart.common.event.*;
import com.scalecart.order.dto.OrderDtos.*;
import com.scalecart.order.port.ProductCatalogPort;
import com.scalecart.order.repository.OutboxRepository;
import com.scalecart.order.saga.OrderSagaConsumer;
import com.scalecart.order.service.*;
import java.math.BigDecimal;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
class OrderCheckoutTest {
    @Autowired CartService cart;
    @Autowired OrderService orders;
    @Autowired OutboxRepository outbox;
    @Autowired OrderSagaConsumer saga;
    @MockitoBean ProductCatalogPort catalog;
    void stubCatalog() {
        when(catalog.getProduct(1L)).thenReturn(new ProductCatalogPort.ProductInfo(1L, "Gadget", new BigDecimal("500.00"), true));
        when(catalog.getProducts(any())).thenReturn(Map.of(1L, new ProductCatalogPort.ProductInfo(1L, "Gadget", new BigDecimal("500.00"), true)));
    }
    @Test void checkoutCreatesPendingOrderAndOutboxEvent() {
        stubCatalog();
        cart.addItem(21L, new AddItemRequest(1L, 2));
        var order = orders.checkout(21L, new CheckoutRequest("tok_success"));
        assertEquals("PENDING", order.status());
        assertEquals(new BigDecimal("1000.00"), order.totalAmount());
        assertTrue(outbox.findAll().stream().anyMatch(o -> o.getTopic().equals(Events.ORDER_CREATED) && o.getAggregateId().equals(String.valueOf(order.id())) && !o.isSent()), "OrderCreated must be in the outbox, unsent until the poller publishes it");
        // saga completion + duplicate delivery must be a no-op the second time
        String json = EventJson.write(new Events.PaymentSucceeded("evt-pay-21", order.id(), 21L, order.totalAmount()));
        saga.onPaymentSucceeded(json);
        saga.onPaymentSucceeded(json);
        assertEquals("CONFIRMED", orders.getOrder(21L, order.id()).status());
        assertEquals(1, outbox.findAll().stream().filter(o -> o.getTopic().equals(Events.ORDER_CONFIRMED) && o.getAggregateId().equals(String.valueOf(order.id()))).count());
    }
    @Test void paymentFailureCancelsOrder() {
        stubCatalog();
        cart.addItem(22L, new AddItemRequest(1L, 1));
        var order = orders.checkout(22L, new CheckoutRequest("tok_fail"));
        saga.onPaymentFailed(EventJson.write(new Events.PaymentFailed("evt-pay-22", order.id(), 22L, order.totalAmount(), "Mock payment failed")));
        assertEquals("CANCELLED", orders.getOrder(22L, order.id()).status());
    }
    @Test void emptyCartCheckoutIsRejected() {
        assertThrows(Exception.class,() -> orders.checkout(23L, new CheckoutRequest("tok_success")));
    }
}
