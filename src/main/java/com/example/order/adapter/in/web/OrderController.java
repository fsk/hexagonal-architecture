package com.example.order.adapter.in.web;

import com.example.order.application.ConfirmOrderUseCase;
import com.example.order.application.CreateOrderUseCase;
import com.example.order.domain.Order;
import com.example.order.domain.OrderStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * <h2>Hexagonal Architecture — Katman: ADAPTER (Primary / Driving / Inbound)</h2>
 *
 * <p><b>Bu sınıf nedir?</b> HTTP dünyası ile uygulama çekirdeği arasındaki köprü.
 * REST isteklerini Use Case çağrılarına çevirir.</p>
 *
 * <p><b>Adapter mı, Port mu?</b> Adapter'dır (Primary / Driving). Dış dünyadan gelen
 * isteği içeriye iletir.</p>
 *
 * <p><b>Görevi nedir?</b></p>
 * <ul>
 *   <li>URL ve HTTP metodunu alır ({@code POST /orders}, {@code POST /orders/{id}/confirm})</li>
 *   <li>İlgili Use Case'i çağırır</li>
 *   <li>Domain nesnesini JSON response'a dönüştürür ({@link OrderResponse})</li>
 * </ul>
 *
 * <p><b>Ne yapmaz?</b> İş kuralı içermez. {@code confirm()} koşullarını kontrol etmez;
 * {@code ConfirmOrderUseCase}'e delegasyon yapar.</p>
 *
 * <p><b>Bağımlılıklar:</b> {@link CreateOrderUseCase} ve {@link ConfirmOrderUseCase}
 * <b>interface</b>'lerine bağlıdır — somut Service sınıflarına değil.</p>
 *
 * <p><b>Alternatif adapter'lar:</b> Aynı Use Case'leri RabbitMQ listener veya CLI de
 * çağırabilir; bu controller'a gerek kalmaz.</p>
 *
 * <p><b>Lombok:</b> {@code @RequiredArgsConstructor} — Use Case port'ları constructor injection ile alınır.</p>
 */
@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final CreateOrderUseCase createOrderUseCase;
    private final ConfirmOrderUseCase confirmOrderUseCase;

    /** Yeni sipariş oluşturur. HTTP 201 Created döner. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create() {
        return OrderResponse.from(createOrderUseCase.execute());
    }

    /** Mevcut siparişi onaylar. HTTP 200 OK döner. */
    @PostMapping("/{id}/confirm")
    public OrderResponse confirm(@PathVariable UUID id) {
        return OrderResponse.from(confirmOrderUseCase.execute(id));
    }

    /** HTTP response DTO — domain nesnesini dış dünyaya açan ince katman. */
    public record OrderResponse(UUID id, OrderStatus status) {
        static OrderResponse from(Order order) {
            return new OrderResponse(order.getId(), order.getStatus());
        }
    }
}
