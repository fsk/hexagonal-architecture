package com.example.order.adapter.out.persistence.jpa;

import com.example.order.domain.Order;

/**
 * <h2>Hexagonal Architecture — Entity ↔ Domain dönüştürücü</h2>
 *
 * <p>Anti-Corruption Layer görevi görür: JPA modeli ile domain modeli birbirine karışmaz.
 * Use Case ve Domain bu sınıfı bilmez; yalnızca {@link JpaOrderRepository} kullanır.</p>
 */
public final class OrderPersistenceMapper {

    private OrderPersistenceMapper() {
    }

    public static OrderEntity toEntity(Order order) {
        OrderEntity entity = new OrderEntity();
        entity.setId(order.getId());
        entity.setStatus(order.getStatus());
        return entity;
    }

    public static Order toDomain(OrderEntity entity) {
        return Order.restore(entity.getId(), entity.getStatus());
    }
}
