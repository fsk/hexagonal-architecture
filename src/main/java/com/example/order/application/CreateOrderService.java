package com.example.order.application;

import com.example.order.application.port.OrderRepository;
import com.example.order.domain.Order;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * <h2>Hexagonal Architecture — Katman: APPLICATION (Use Case implementasyonu)</h2>
 *
 * <p><b>Bu sınıf nedir?</b> {@link CreateOrderUseCase} port'unun somut implementasyonu.
 * Use Case / Application Service olarak adlandırılır.</p>
 *
 * <p><b>Port mu, Adapter mı?</b> İkisi de değil. Port'u <b>uygular</b> (implements),
 * dış teknolojiye bağlanmaz.</p>
 *
 * <p><b>Görevi nedir — Orkestrasyon:</b> Senaryonun adımlarını sırayla çalıştırır:</p>
 * <ol>
 *   <li>{@link Order#create()} ile domain nesnesi oluştur</li>
 *   <li>{@link OrderRepository#save(Order)} ile kaydet</li>
 * </ol>
 *
 * <p><b>İş kuralı burada yazılmaz.</b> "Sipariş CREATED ile başlar" kuralı
 * {@link Order#create()} içindedir. Bu sınıf sadece adımları birleştirir.</p>
 *
 * <p><b>Bağımlılıklar:</b> Yalnızca {@link OrderRepository} <b>port</b>'una bağlıdır;
 * {@code InMemoryOrderRepository} veya JPA sınıfını import etmez.</p>
 *
 * <p><b>Spring:</b> {@code @Service} ile bean olarak kaydedilir; {@link OrderRepository} port'u
 * constructor injection ile alınır. Somut repository seçimi {@code @Profile} ile adapter'da yapılır.</p>
 *
 * <p><b>Lombok:</b> {@code @RequiredArgsConstructor} — constructor injection.</p>
 */
@Service
@RequiredArgsConstructor
public class CreateOrderService implements CreateOrderUseCase {

    private final OrderRepository orderRepository;

    @Override
    public Order execute() {
        Order order = Order.create();
        return orderRepository.save(order);
    }
}
