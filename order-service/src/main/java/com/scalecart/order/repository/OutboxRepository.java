package com.scalecart.order.repository;

import com.scalecart.order.domain.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxRepository extends JpaRepository<OutboxEvent, String> {}
