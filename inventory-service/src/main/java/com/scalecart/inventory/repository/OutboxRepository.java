package com.scalecart.inventory.repository;

import com.scalecart.inventory.domain.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxRepository extends JpaRepository<OutboxEvent, String> {}
