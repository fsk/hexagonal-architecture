package com.example.order.application;

import com.example.order.domain.Order;

/**
 * <h2>Hexagonal Architecture — Katman: APPLICATION (Primary / Inbound Port)</h2>
 *
 * <p><b>Bu sınıf nedir?</b> "Yeni sipariş oluştur" senaryosunun dış dünyaya açık sözleşmesi.
 * Primary (Driving / Inbound) Port'tur.</p>
 *
 * <p><b>Port mu, Use Case mi?</b> İkisi birden: Port = arayüz, Use Case = senaryo adı.
 * Somut akış {@link CreateOrderService} sınıfındadır.</p>
 *
 * <p><b>Görevi nedir?</b> Dış dünyaya şunu tanımlar: "Benim uygulamam sipariş oluşturabilir."
 * HTTP, RabbitMQ veya test kodu bu interface üzerinden uygulamayı çağırır.</p>
 *
 * <p><b>Kim çağırır?</b> {@code OrderController} (HTTP adapter), ileride mesaj dinleyicileri.</p>
 *
 * <p><b>Kim implement eder?</b> {@link CreateOrderService}.</p>
 *
 * <p><b>Örnek akış:</b> Controller → {@code createOrderUseCase.execute()} → yeni {@link Order}.</p>
 */
public interface CreateOrderUseCase {

    /** Yeni bir sipariş oluşturur ve kaydedilmiş halini döner. */
    Order execute();
}
