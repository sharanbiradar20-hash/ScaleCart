package com.scalecart.common.outbox;

import jakarta.persistence.*;
import org.slf4j.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Polls this service's outbox_events table and publishes unsent rows.
// Claims rows with FOR UPDATE SKIP LOCKED + a short lease so multiple replicas never double-publish,
// and performs Kafka I/O outside any DB transaction so connections aren't held open on network calls.
@Component
@ConditionalOnBean(KafkaTemplate.class)
@ConditionalOnProperty(name = "scalecart.outbox.enabled", havingValue = "true")
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private static final Duration LEASE_DURATION = Duration.ofSeconds(30);

    private record PendingEvent(String eventId, String topic, String key, String payload) {}

    private final KafkaTemplate<String, String> kafka;
    private final TransactionTemplate tx;

    @PersistenceContext
    private EntityManager em;

    public OutboxPublisher(KafkaTemplate<String, String> kafka, PlatformTransactionManager txManager) {
        this.kafka = kafka;
        this.tx = new TransactionTemplate(txManager);
    }

    @Scheduled(fixedDelayString = "${scalecart.outbox.poll-ms:1000}")
    public void publishPending() {
        List<PendingEvent> batch = claimBatch();
        for (PendingEvent evt : batch) {
            try {
                kafka.send(evt.topic(), evt.key(), evt.payload()).get();
                markSent(evt.eventId());
            } catch (Exception e) {
                log.warn("Outbox publish failed event={} topic={}: {}", evt.eventId(), evt.topic(), e.getMessage());
                releaseClaim(evt.eventId());
            }
        }
    }

    @SuppressWarnings("unchecked")
    private List<PendingEvent> claimBatch() {
        List<PendingEvent> claimed = tx.execute(status -> {
            Instant now = Instant.now();
            Timestamp nowTs = Timestamp.from(now);
            Timestamp lockUntilTs = Timestamp.from(now.plus(LEASE_DURATION));
            List<Object[]> rows = em.createNativeQuery(
                "SELECT event_id, topic, aggregate_id, payload "
                + "FROM outbox_events "
                + "WHERE sent = false AND (locked_until IS NULL OR locked_until < :now) "
                + "ORDER BY created_at "
                + "LIMIT 50 "
                + "FOR UPDATE SKIP LOCKED"
            ).setParameter("now", nowTs).getResultList();

            List<PendingEvent> events = new ArrayList<>(rows.size());
            for (Object[] r : rows) {
                String eventId = (String) r[0];
                em.createNativeQuery("UPDATE outbox_events SET locked_until = :lockUntil WHERE event_id = :id")
                    .setParameter("lockUntil", lockUntilTs)
                    .setParameter("id", eventId)
                    .executeUpdate();
                events.add(new PendingEvent(eventId, (String) r[1], (String) r[2], (String) r[3]));
            }
            return events;
        });
        return claimed == null ? List.of() : claimed;
    }

    private void markSent(String eventId) {
        tx.executeWithoutResult(status ->
            em.createNativeQuery("UPDATE outbox_events SET sent = true, locked_until = NULL WHERE event_id = :id")
                .setParameter("id", eventId)
                .executeUpdate()
        );
    }

    private void releaseClaim(String eventId) {
        tx.executeWithoutResult(status ->
            em.createNativeQuery("UPDATE outbox_events SET locked_until = NULL WHERE event_id = :id")
                .setParameter("id", eventId)
                .executeUpdate()
        );
    }
}
