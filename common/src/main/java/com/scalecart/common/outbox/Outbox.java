package com.scalecart.common.outbox;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
// Transactional outbox: the event row is written in the SAME database transaction as the business change,
// then a poller publishes it to Kafka and marks it sent. If the service crashes in between, the event is not lost.

public class Outbox {
    @MappedSuperclass public static abstract class Base {
        @Id @Column(name = "event_id") private String eventId;
        @Column(nullable = false) private String topic;
        @Column(name = "aggregate_id", nullable = false) private String aggregateId;
        @Column(nullable = false, length = 8000) private String payload;
        @Column(nullable = false) private boolean sent = false;
        @Column(name = "locked_until") private Instant lockedUntil;
        @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();
        protected Base() {}
        protected Base(String eventId, String topic, String aggregateId, String payload) {
            this.eventId = eventId;
            this.topic = topic;
            this.aggregateId = aggregateId;
            this.payload = payload;
        }
        public String getEventId() {
            return eventId;
        }
        public String getTopic() {
            return topic;
        }
        public String getAggregateId() {
            return aggregateId;
        }
        public String getPayload() {
            return payload;
        }
        public boolean isSent() {
            return sent;
        }
        public void setSent(boolean s) {
            this.sent = s;
        }
        public Instant getCreatedAt() {
            return createdAt;
        }
    }
    public static String newEventId() {
        return UUID.randomUUID().toString();
    }
}
