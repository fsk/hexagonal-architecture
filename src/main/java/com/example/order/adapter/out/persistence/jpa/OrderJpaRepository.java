package com.example.order.adapter.out.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Spring Data JPA — doğrudan {@link OrderEntity} ile çalışır, domain {@link com.example.order.domain.Order} bilmez.
 */
public interface OrderJpaRepository extends JpaRepository<OrderEntity, UUID> {
}
