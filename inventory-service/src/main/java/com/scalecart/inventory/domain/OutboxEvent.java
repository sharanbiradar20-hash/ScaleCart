package com.scalecart.inventory.domain;

import com.scalecart.common.outbox.Outbox;
import jakarta.persistence.*;

@Entity
@Table(name = "outbox_events")
public class OutboxEvent extends Outbox.Base {
    protected OutboxEvent() {}
    public OutboxEvent(String eventId, String topic, String aggregateId, String payload) {
        super(eventId, topic, aggregateId, payload);
    }
}
