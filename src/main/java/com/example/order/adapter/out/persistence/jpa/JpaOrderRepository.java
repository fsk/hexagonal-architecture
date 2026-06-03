package com.example.order.adapter.out.persistence.jpa;

import com.example.order.application.port.OrderRepository;
import com.example.order.domain.Order;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

/**
 * <h2>Hexagonal Architecture — Outbound Adapter (PostgreSQL / JPA)</h2>
 *
 * <p>{@link OrderRepository} port'unu uygular. Akış:</p>
 * <ol>
 *   <li>Domain → {@link OrderPersistenceMapper#toEntity(Order)}</li>
 *   <li>{@link OrderJpaRepository#save} ile kaydet</li>
 *   <li>Entity → {@link OrderPersistenceMapper#toDomain(OrderEntity)} ile domain'e dön</li>
 * </ol>
 *
 * <p><b>Spring:</b> {@code @Service} + {@code @Profile("postgres")} — PostgreSQL profili aktifken kullanılır.</p>
 */
@Service
@Profile("postgres")
@RequiredArgsConstructor
public class JpaOrderRepository implements OrderRepository {

    private final OrderJpaRepository orderJpaRepository;

    @Override
    public Order save(Order order) {
        OrderEntity entity = OrderPersistenceMapper.toEntity(order);
        OrderEntity saved = orderJpaRepository.save(entity);
        return OrderPersistenceMapper.toDomain(saved);
    }

    @Override
    public Optional<Order> findById(UUID id) {
        return orderJpaRepository.findById(id).map(OrderPersistenceMapper::toDomain);
    }
}
