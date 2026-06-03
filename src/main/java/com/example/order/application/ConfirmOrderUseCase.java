package com.example.order.application;

import com.example.order.domain.Order;

import java.util.UUID;

/**
 * <h2>Hexagonal Architecture — Katman: APPLICATION (Primary / Inbound Port)</h2>
 *
 * <p><b>Bu sınıf nedir?</b> "Siparişi onayla" senaryosunun dış dünyaya açık sözleşmesi.
 * Primary (Driving / Inbound) Port'tur.</p>
 *
 * <p><b>Görevi nedir?</b> Dış dünyaya şunu tanımlar: "Verilen id'deki siparişi onaylayabilirim."
 * Onay kuralları (CREATED mı, zaten CONFIRMED mi) bu interface'te değil,
 * {@link com.example.order.domain.Order#confirm()} metodundadır.</p>
 *
 * <p><b>Kim çağırır?</b> {@code OrderController} — {@code POST /orders/{id}/confirm}.</p>
 *
 * <p><b>Kim implement eder?</b> {@link ConfirmOrderService}.</p>
 *
 * <p><b>Örnek akış:</b> Controller → {@code confirmOrderUseCase.execute(id)} →
 * sipariş bulunur → {@code order.confirm()} → kaydedilir.</p>
 */
public interface ConfirmOrderUseCase {

    /**
     * Belirtilen siparişi onaylar.
     *
     * @param orderId onaylanacak siparişin benzersiz kimliği
     * @return onaylanmış sipariş
     * @throws IllegalArgumentException sipariş bulunamazsa
     * @throws IllegalStateException sipariş onaylanamaz durumdaysa (domain kuralı)
     */
    Order execute(UUID orderId);
}
