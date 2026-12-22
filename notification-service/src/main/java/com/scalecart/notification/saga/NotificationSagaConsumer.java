package com.scalecart.notification.saga;

import com.scalecart.common.event.*;
import com.scalecart.notification.domain.ProcessedEvent;
import com.scalecart.notification.repository.ProcessedEventRepository;
import com.scalecart.notification.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
// Logs one notification per order status change, driven purely by saga events.

@Component
public class NotificationSagaConsumer {
    private final NotificationService notifications;
    private final ProcessedEventRepository processed;
    public NotificationSagaConsumer(NotificationService notifications, ProcessedEventRepository processed) {
        this.notifications = notifications;
        this.processed = processed;
    }
    @KafkaListener(topics = Events.ORDER_CREATED) @Transactional public void onCreated(String json) {
        var e = EventJson.read(json, Events.OrderCreated.class);
        if (processed.existsById(e.eventId())) return;
        processed.save(new ProcessedEvent(e.eventId()));
        notifications.notifyUser(e.userId(), e.orderId(), "ORDER_CREATED", "Order " + e.orderId() + " created and pending payment");
    }
    @KafkaListener(topics = Events.ORDER_CONFIRMED) @Transactional public void onConfirmed(String json) {
        var e = EventJson.read(json, Events.OrderConfirmed.class);
        if (processed.existsById(e.eventId())) return;
        processed.save(new ProcessedEvent(e.eventId()));
        notifications.notifyUser(e.userId(), e.orderId(), "ORDER_CONFIRMED", "Order " + e.orderId() + " confirmed");
    }
    @KafkaListener(topics = Events.ORDER_CANCELLED) @Transactional public void onCancelled(String json) {
        var e = EventJson.read(json, Events.OrderCancelled.class);
        if (processed.existsById(e.eventId())) return;
        processed.save(new ProcessedEvent(e.eventId()));
        notifications.notifyUser(e.userId(), e.orderId(), "ORDER_CANCELLED", "Order " + e.orderId() + " cancelled: " + e.reason());
    }
}
