package com.scalecart.order.repository;

import com.scalecart.order.domain.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserIdOrderByIdDesc(Long userId);
    Optional<Order> findByIdAndUserId(Long id, Long userId);
}
