package com.scalecart.inventory.repository;

import com.scalecart.inventory.domain.CancelledOrder;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.sql.Timestamp;
import java.time.Instant;

public interface CancelledOrderRepository extends JpaRepository<CancelledOrder, Long> {
    @Modifying
    @Query(
        value = "INSERT INTO cancelled_orders(order_id, created_at) VALUES (:orderId, :ts) ON CONFLICT (order_id) DO NOTHING",
        nativeQuery = true
    )
    int tryMarkCancelled(@Param("orderId") Long orderId, @Param("ts") Timestamp createdAt);

    default void markCancelled(Long orderId) {
        tryMarkCancelled(orderId, Timestamp.from(Instant.now()));
    }
}
