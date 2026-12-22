package com.scalecart.inventory;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import com.scalecart.common.event.*;
import com.scalecart.inventory.repository.OutboxRepository;
import com.scalecart.inventory.saga.InventorySagaConsumer;
import com.scalecart.inventory.service.InventoryService;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class InventorySagaDuplicateTest {
    @Autowired InventoryService inventory;
    @Autowired InventorySagaConsumer saga;
    @Autowired OutboxRepository outbox;
    @Test void duplicateOrderCreatedReservesOnlyOnce() {
        inventory.setStock(77L, 10);
        String json = EventJson.write(new Events.OrderCreated("evt-order-77", 770L, 5L, new BigDecimal("100.00"), "tok_success", List.of(new Events.Item(77L, 3))));
        saga.onOrderCreated(json);
        saga.onOrderCreated(json);
        assertEquals(7, inventory.getStock(77L), "duplicate delivery must not reserve twice");
        assertEquals(1, outbox.findAll().stream().filter(o -> o.getTopic().equals(Events.STOCK_RESERVED)).count());
        // compensation: payment failure releases the reservation, duplicate failure is also a no-op
        String fail = EventJson.write(new Events.PaymentFailed("evt-fail-77", 770L, 5L, new BigDecimal("100.00"), "Mock payment failed"));
        saga.onPaymentFailed(fail);
        saga.onPaymentFailed(fail);
        assertEquals(10, inventory.getStock(77L));
    }
    @Test void insufficientStockIsRejected() {
        inventory.setStock(78L, 1);
        saga.onOrderCreated(EventJson.write(new Events.OrderCreated("evt-order-78", 780L, 5L, new BigDecimal("100.00"), "tok_success", List.of(new Events.Item(78L, 5)))));
        assertEquals(1, inventory.getStock(78L));
        assertTrue(outbox.findAll().stream().anyMatch(o -> o.getTopic().equals(Events.STOCK_REJECTED)));
    }
    @Test void outOfOrderPaymentFailedPreventsLaterReservation() {
        inventory.setStock(79L, 5);
        saga.onPaymentFailed(EventJson.write(new Events.PaymentFailed("evt-fail-79", 790L, 5L, new BigDecimal("100.00"), "Mock payment failed")));
        saga.onOrderCreated(EventJson.write(new Events.OrderCreated("evt-order-79", 790L, 5L, new BigDecimal("100.00"), "tok_success", List.of(new Events.Item(79L, 2)))));
        assertEquals(5, inventory.getStock(79L), "stock must not be reserved for an already-failed order");
    }
}
