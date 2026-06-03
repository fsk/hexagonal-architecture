package com.example.order.adapter.out.persistence.jpa;

import com.example.order.domain.OrderStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * <h2>Hexagonal Architecture — JPA persistence modeli (Domain'den AYRI)</h2>
 *
 * <p>Veritabanı tablosunun Java karşılığıdır. {@link com.example.order.domain.Order}
 * ile karıştırılmamalı — iş kuralları domain'de, kolon/tablo detayı burada kalır.</p>
 */
@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class OrderEntity {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;
}
