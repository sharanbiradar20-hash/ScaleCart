package com.scalecart.notification.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "processed_events")
public class ProcessedEvent extends com.scalecart.common.outbox.ProcessedEvent.Base {
    protected ProcessedEvent() {}
    public ProcessedEvent(String eventId) {
        super(eventId);
    }
}
