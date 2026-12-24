package com.scalecart.common.outbox;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Locale;

// Atomically records an idempotency key inside the caller's active transaction without aborting it on duplicates.
// Uses PostgreSQL's native ON CONFLICT DO NOTHING in production and an H2-compatible guarded INSERT in tests.
@Component
public class ProcessedEventClaimer {
    private final boolean isPostgres;

    @PersistenceContext
    private EntityManager em;

    public ProcessedEventClaimer(ObjectProvider<DataSource> dataSourceProvider) {
        boolean pg = false;
        DataSource ds = dataSourceProvider.getIfAvailable();
        if (ds != null) {
            try (Connection conn = ds.getConnection()) {
                String product = conn.getMetaData().getDatabaseProductName();
                pg = product != null && product.toLowerCase(Locale.ROOT).contains("postgres");
            } catch (Exception ignored) {}
        }
        this.isPostgres = pg;
    }

    public boolean claimEvent(String eventId) {
        Timestamp now = Timestamp.from(Instant.now());
        if (isPostgres) {
            int inserted = em.createNativeQuery(
                "INSERT INTO processed_events(event_id, processed_at) VALUES (:id, :ts) ON CONFLICT (event_id) DO NOTHING"
            ).setParameter("id", eventId).setParameter("ts", now).executeUpdate();
            return inserted > 0;
        }
        int inserted = em.createNativeQuery(
            "INSERT INTO processed_events(event_id, processed_at) "
            + "SELECT :id, :ts WHERE NOT EXISTS (SELECT 1 FROM processed_events WHERE event_id = :id)"
        ).setParameter("id", eventId).setParameter("ts", now).executeUpdate();
        return inserted > 0;
    }

    public void markCancelledOrder(Long orderId) {
        Timestamp now = Timestamp.from(Instant.now());
        if (isPostgres) {
            em.createNativeQuery(
                "INSERT INTO cancelled_orders(order_id, created_at) VALUES (:id, :ts) ON CONFLICT (order_id) DO NOTHING"
            ).setParameter("id", orderId).setParameter("ts", now).executeUpdate();
            return;
        }
        em.createNativeQuery(
            "INSERT INTO cancelled_orders(order_id, created_at) "
            + "SELECT :id, :ts WHERE NOT EXISTS (SELECT 1 FROM cancelled_orders WHERE order_id = :id)"
        ).setParameter("id", orderId).setParameter("ts", now).executeUpdate();
    }
}
