package com.scalecart.notification.repository;

import com.scalecart.notification.domain.ProcessedEvent;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.sql.Timestamp;
import java.time.Instant;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
    @Modifying
    @Query(
        value = "INSERT INTO processed_events(event_id, processed_at) VALUES (:id, :ts) ON CONFLICT (event_id) DO NOTHING",
        nativeQuery = true
    )
    int tryMarkProcessed(@Param("id") String eventId, @Param("ts") Timestamp processedAt);

    default boolean claim(String eventId) {
        return tryMarkProcessed(eventId, Timestamp.from(Instant.now())) > 0;
    }
}
