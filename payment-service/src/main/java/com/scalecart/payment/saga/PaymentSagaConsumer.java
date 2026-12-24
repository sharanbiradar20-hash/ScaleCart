package com.scalecart.payment.saga;

import com.scalecart.common.event.*;
import com.scalecart.common.outbox.Outbox;
import com.scalecart.common.outbox.ProcessedEventClaimer;
import com.scalecart.payment.domain.*;
import com.scalecart.payment.repository.*;
import com.scalecart.payment.service.PaymentService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Saga step: charge the mock gateway once stock is reserved. Payment row + outcome event commit together via outbox.
@Component
public class PaymentSagaConsumer {
    private final PaymentService payments;
    private final OutboxRepository outbox;
    private final ProcessedEventClaimer claimer;

    public PaymentSagaConsumer(PaymentService payments, OutboxRepository outbox, ProcessedEventClaimer claimer) {
        this.payments = payments;
        this.outbox = outbox;
        this.claimer = claimer;
    }

    @KafkaListener(topics = Events.STOCK_RESERVED)
    @Transactional
    public void onStockReserved(String json) {
        var e = EventJson.read(json, Events.StockReserved.class);
        if (!claimer.claimEvent(e.eventId())) {
            return;
        }
        Payment p = payments.charge(e.orderId(), e.userId(), e.totalAmount(), e.paymentToken());
        String id = Outbox.newEventId();
        if ("SUCCEEDED".equals(p.getStatus())) {
            outbox.save(new OutboxEvent(
                id,
                Events.PAYMENT_SUCCEEDED,
                String.valueOf(e.orderId()),
                EventJson.write(new Events.PaymentSucceeded(id, e.orderId(), e.userId(), e.totalAmount()))
            ));
        } else {
            outbox.save(new OutboxEvent(
                id,
                Events.PAYMENT_FAILED,
                String.valueOf(e.orderId()),
                EventJson.write(new Events.PaymentFailed(id, e.orderId(), e.userId(), e.totalAmount(), "Mock payment failed"))
            ));
        }
    }
}
