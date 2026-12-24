package com.scalecart.inventory.repository;

import com.scalecart.inventory.domain.CancelledOrder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CancelledOrderRepository extends JpaRepository<CancelledOrder, Long> {}
