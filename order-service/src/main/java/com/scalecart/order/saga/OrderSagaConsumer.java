package com.scalecart.order.saga;

import com.scalecart.common.event.*;
import com.scalecart.common.outbox.Outbox;
import com.scalecart.common.outbox.ProcessedEventClaimer;
import com.scalecart.order.domain.*;
import com.scalecart.order.repository.*;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Saga step: payment/stock outcome decides the final order status. Duplicate events are ignored atomically via processed_events.
@Component
public class OrderSagaConsumer {
    private final OrderRepository orders;
    private final OutboxRepository outbox;
    private final ProcessedEventClaimer claimer;

    public OrderSagaConsumer(OrderRepository orders, OutboxRepository outbox, ProcessedEventClaimer claimer) {
        this.orders = orders;
        this.outbox = outbox;
        this.claimer = claimer;
    }

    @KafkaListener(topics = Events.PAYMENT_SUCCEEDED)
    @Transactional
    public void onPaymentSucceeded(String json) {
        var e = EventJson.read(json, Events.PaymentSucceeded.class);
        if (!claimer.claimEvent(e.eventId())) {
            return;
        }
        orders.findById(e.orderId()).ifPresent(o -> {
            if (o.getStatus() == OrderStatus.PENDING) {
                o.setStatus(OrderStatus.CONFIRMED);
                orders.save(o);
                String id = Outbox.newEventId();
                outbox.save(new OutboxEvent(
                    id,
                    Events.ORDER_CONFIRMED,
                    String.valueOf(o.getId()),
                    EventJson.write(new Events.OrderConfirmed(id, o.getId(), o.getUserId()))
                ));
            }
        });
    }

    @KafkaListener(topics = Events.PAYMENT_FAILED)
    @Transactional
    public void onPaymentFailed(String json) {
        var e = EventJson.read(json, Events.PaymentFailed.class);
        if (!claimer.claimEvent(e.eventId())) {
            return;
        }
        cancel(e.orderId(), e.reason());
    }

    @KafkaListener(topics = Events.STOCK_REJECTED)
    @Transactional
    public void onStockRejected(String json) {
        var e = EventJson.read(json, Events.StockRejected.class);
        if (!claimer.claimEvent(e.eventId())) {
            return;
        }
        cancel(e.orderId(), e.reason());
    }

    private void cancel(Long orderId, String reason) {
        orders.findById(orderId).ifPresent(o -> {
            if (o.getStatus() == OrderStatus.PENDING) {
                o.setStatus(OrderStatus.CANCELLED);
                orders.save(o);
                String id = Outbox.newEventId();
                outbox.save(new OutboxEvent(
                    id,
                    Events.ORDER_CANCELLED,
                    String.valueOf(o.getId()),
                    EventJson.write(new Events.OrderCancelled(id, o.getId(), o.getUserId(), reason))
                ));
            }
        });
    }
}
