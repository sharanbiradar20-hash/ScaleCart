package com.scalecart.inventory.repository;

import com.scalecart.inventory.domain.StockReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface StockReservationRepository extends JpaRepository<StockReservation, Long> {
    Optional<StockReservation> findByOrderIdAndProductId(Long orderId, Long productId);
    List<StockReservation> findByOrderId(Long orderId);
}
