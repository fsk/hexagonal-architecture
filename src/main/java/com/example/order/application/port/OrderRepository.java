package com.example.order.application.port;

import com.example.order.domain.Order;

import java.util.Optional;
import java.util.UUID;

/**
 * <h2>Hexagonal Architecture — Katman: APPLICATION (Secondary / Outbound Port)</h2>
 *
 * <p><b>Bu sınıf nedir?</b> Uygulama çekirdeğinin dış dünyaya söylediği <b>sözleşme</b> (Port).
 * Bir Java {@code interface}'idir.</p>
 *
 * <p><b>Port mu, Adapter mı?</b> Port'tur. Somut uygulama (InMemory, PostgreSQL, MongoDB)
 * adapter katmanında yazılır.</p>
 *
 * <p><b>Görevi nedir?</b> Use Case'lere şunu söyler: "Siparişi kaydedebilir ve id ile
 * bulabilirsin." <b>Nasıl</b> saklandığını (bellek, SQL, NoSQL) bilmez ve bilmemelidir.</p>
 *
 * <p><b>Kim implement eder?</b> {@code adapter/out/persistence/InMemoryOrderRepository}
 * (şu an). İleride {@code JpaOrderRepository} takılabilir — bu interface değişmez.</p>
 *
 * <p><b>Kim kullanır?</b> {@code CreateOrderService}, {@code ConfirmOrderService}.</p>
 *
 * <p><b>Neden interface?</b> Application katmanını depolama teknolojisinden ayırmak için.
 * PostgreSQL'e geçince yalnızca adapter ve config değişir; Use Case'ler aynı kalır.</p>
 */
public interface OrderRepository {

    /** Siparişi kalıcı depoya yazar (veya bellekte günceller). */
    Order save(Order order);

    /** Verilen id ile sipariş arar; bulunamazsa boş {@code Optional} döner. */
    Optional<Order> findById(UUID id);
}
