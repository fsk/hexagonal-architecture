package com.example.order.adapter.out.persistence;

import com.example.order.application.port.OrderRepository;
import com.example.order.domain.Order;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <h2>Hexagonal Architecture — Katman: ADAPTER (Secondary / Driven / Outbound)</h2>
 *
 * <p><b>Bu sınıf nedir?</b> {@link OrderRepository} port'unun bellekte (RAM) çalışan
 * somut uygulaması. Secondary (Driven / Outbound) Adapter'dır.</p>
 *
 * <p><b>Adapter mı, Port mu?</b> Adapter'dır. Port'u <b>implement eder</b>;
 * Application katmanı bu sınıfı bilmez, yalnızca {@link OrderRepository} interface'ini bilir.</p>
 *
 * <p><b>Görevi nedir?</b> Siparişleri {@code Map} içinde saklar. Uygulama yeniden
 * başlatılınca veriler silinir — bu bilinçli bir tercihtir (öğrenme ve test kolaylığı).</p>
 *
 * <p><b>Neden InMemory?</b> Hexagonal Architecture'ı anlamak için önce depolama detayını
 * (SQL, JPA, migration) ayırırız. İleride {@code JpaOrderRepository} yazıldığında
 * Use Case'ler değişmez; yalnızca aktif {@code @Profile} değişir.</p>
 *
 * <p><b>Spring:</b> {@code @Service} + {@code @Profile("!postgres")} — varsayılan depolama adapter'ı.</p>
 */
@Service
@Profile("!postgres")
public class InMemoryOrderRepository implements OrderRepository {

    private final Map<UUID, Order> store = new ConcurrentHashMap<>();

    @Override
    public Order save(Order order) {
        store.put(order.getId(), order);
        return order;
    }

    @Override
    public Optional<Order> findById(UUID id) {
        return Optional.ofNullable(store.get(id));
    }
}
