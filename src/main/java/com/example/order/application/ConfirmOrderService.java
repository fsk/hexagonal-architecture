package com.example.order.application;

import com.example.order.application.port.OrderRepository;
import com.example.order.domain.Order;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * <h2>Hexagonal Architecture — Katman: APPLICATION (Use Case implementasyonu)</h2>
 *
 * <p><b>Bu sınıf nedir?</b> {@link ConfirmOrderUseCase} port'unun somut implementasyonu.</p>
 *
 * <p><b>Görevi nedir — Orkestrasyon:</b> "Siparişi onayla" senaryosunun adımlarını yürütür:</p>
 * <ol>
 *   <li>{@link OrderRepository#findById(UUID)} ile siparişi bul</li>
 *   <li>{@link Order#confirm()} ile domain kuralını uygula</li>
 *   <li>{@link OrderRepository#save(Order)} ile güncel halini kaydet</li>
 * </ol>
 *
 * <p><b>Dikkat — sorumluluk ayrımı:</b></p>
 * <ul>
 *   <li>"Sipariş bulunamadı" → bu sınıf (application seviyesi)</li>
 *   <li>"Zaten onaylanmış" → {@link Order#confirm()} (domain seviyesi)</li>
 * </ul>
 *
 * <p>Bu ayrım Hexagonal'ın özüdür: Use Case <b>ne zaman</b> confirm çağrılacağını bilir,
 * Domain <b>confirm edilip edilemeyeceğini</b> bilir.</p>
 *
 * <p><b>Spring:</b> {@code @Service} — Spring component scan ile bean; port bağımlılığı constructor ile.</p>
 */
@Service
@RequiredArgsConstructor
public class ConfirmOrderService implements ConfirmOrderUseCase {

    private final OrderRepository orderRepository;

    @Override
    public Order execute(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Sipariş bulunamadı: " + orderId));
        order.confirm();
        return orderRepository.save(order);
    }
}
