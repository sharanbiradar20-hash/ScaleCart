package com.scalecart.payment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import com.scalecart.common.event.*;
import com.scalecart.payment.repository.*;
import com.scalecart.payment.saga.PaymentSagaConsumer;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class PaymentSagaDuplicateTest {
    @Autowired PaymentSagaConsumer saga;
    @Autowired PaymentRepository payments;
    @Autowired OutboxRepository outbox;
    @Test void duplicateStockReservedChargesOnlyOnce() {
        String json = EventJson.write(new Events.StockReserved("evt-stock-99", 990L, 5L, new BigDecimal("250.00"), "tok_success"));
        saga.onStockReserved(json);
        saga.onStockReserved(json);
        assertEquals(1, payments.findAll().stream().filter(p -> p.getOrderId() == 990L).count());
        assertEquals(1, outbox.findAll().stream().filter(o -> o.getTopic().equals(Events.PAYMENT_SUCCEEDED)).count());
    }
}
