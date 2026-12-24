package com.scalecart.inventory.saga;

import com.scalecart.common.event.*;
import com.scalecart.common.outbox.Outbox;
import com.scalecart.common.outbox.ProcessedEventClaimer;
import com.scalecart.inventory.domain.*;
import com.scalecart.inventory.repository.*;
import com.scalecart.inventory.service.InventoryService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

// Saga step: reserve stock for OrderCreated; release it again if payment later fails (compensation).
@Component
public class InventorySagaConsumer {
    private final InventoryService inventory;
    private final OutboxRepository outbox;
    private final ProcessedEventClaimer claimer;
    private final CancelledOrderRepository cancelledOrders;

    public InventorySagaConsumer(
        InventoryService inventory,
        OutboxRepository outbox,
        ProcessedEventClaimer claimer,
        CancelledOrderRepository cancelledOrders
    ) {
        this.inventory = inventory;
        this.outbox = outbox;
        this.claimer = claimer;
        this.cancelledOrders = cancelledOrders;
    }

    @KafkaListener(topics = Events.ORDER_CREATED)
    @Transactional
    public void onOrderCreated(String json) {
        var e = EventJson.read(json, Events.OrderCreated.class);
        if (!claimer.claimEvent(e.eventId())) {
            return;
        }
        // If PaymentFailed arrived out of order before OrderCreated, do not reserve stock that would leak.
        if (cancelledOrders.existsById(e.orderId())) {
            return;
        }
        List<Events.Item> reserved = new ArrayList<>();
        boolean ok = true;
        for (var item : e.items()) {
            if (inventory.reserve(e.orderId(), item.productId(), item.quantity())) {
                reserved.add(item);
            } else {
                ok = false;
                break;
            }
        }
        String id = Outbox.newEventId();
        if (ok) {
            outbox.save(new OutboxEvent(
                id,
                Events.STOCK_RESERVED,
                String.valueOf(e.orderId()),
                EventJson.write(new Events.StockReserved(id, e.orderId(), e.userId(), e.totalAmount(), e.paymentToken()))
            ));
        } else {
            reserved.forEach(i -> inventory.release(e.orderId(), i.productId()));
            outbox.save(new OutboxEvent(
                id,
                Events.STOCK_REJECTED,
                String.valueOf(e.orderId()),
                EventJson.write(new Events.StockRejected(id, e.orderId(), e.userId(), "Insufficient stock"))
            ));
        }
    }

    @KafkaListener(topics = Events.PAYMENT_FAILED)
    @Transactional
    public void onPaymentFailed(String json) {
        var e = EventJson.read(json, Events.PaymentFailed.class);
        if (!claimer.claimEvent(e.eventId())) {
            return;
        }
        claimer.markCancelledOrder(e.orderId());
        inventory.releaseOrder(e.orderId());
    }
}
