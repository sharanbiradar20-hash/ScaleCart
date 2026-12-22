package com.scalecart.payment.repository;

import com.scalecart.payment.domain.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxRepository extends JpaRepository<OutboxEvent, String> {}
