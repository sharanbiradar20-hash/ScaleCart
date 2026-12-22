package com.scalecart.common.outbox;

import jakarta.persistence.*;
import java.time.Instant;
// Idempotent consumer record: event_id is the primary key, inserted in the consumer transaction.

public class ProcessedEvent {
    @MappedSuperclass public static abstract class Base {
        @Id @Column(name = "event_id") private String eventId;
        @Column(name = "processed_at", nullable = false) private Instant processedAt = Instant.now();
        protected Base() {}
        protected Base(String eventId) {
            this.eventId = eventId;
        }
        public String getEventId() {
            return eventId;
        }
    }
}
