package com.scalecart.common.outbox;

import jakarta.persistence.*;
import org.slf4j.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
// Polls this service's outbox_events table and publishes unsent rows. Uses native SQL so one publisher works in every service that has the table.

@Component
@ConditionalOnBean(KafkaTemplate.class)
@ConditionalOnProperty(name = "scalecart.outbox.enabled", havingValue = "true")
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private final KafkaTemplate<String, String> kafka;
    @PersistenceContext private EntityManager em;
    public OutboxPublisher(KafkaTemplate<String, String> kafka) {
        this.kafka = kafka;
    }
    @Scheduled(fixedDelayString = "${scalecart.outbox.poll-ms:1000}") @Transactional public void publishPending() {
        List<Object[] > rows = em.createNativeQuery("select event_id,topic,aggregate_id,payload from outbox_events where sent=false order by created_at limit 50").getResultList();
        for (Object[] r : rows) {
            String eventId = (String) r[0], topic = (String) r[1], key = (String) r[2], payload = (String) r[3];
            try {
                kafka.send(topic, key, payload).get();
                em.createNativeQuery("update outbox_events set sent=true where event_id=:id").setParameter("id", eventId).executeUpdate();
            } catch (Exception e) {
                log.warn("Outbox publish failed event={} topic={}: {}", eventId, topic, e.getMessage());
            }
        }
    }
}
