package com.example.order.domain;

/**
 * <h2>Hexagonal Architecture — Katman: DOMAIN</h2>
 *
 * <p><b>Bu sınıf nedir?</b> Siparişin yaşam döngüsündeki durumları tanımlayan enum.
 * İş dilinin (ubiquitous language) parçasıdır: "sipariş oluşturuldu", "sipariş onaylandı".</p>
 *
 * <p><b>Ne değildir?</b> Veritabanı kolonu tanımı değildir ({@code @Column} yok),
 * API response sınıfı değildir.</p>
 *
 * <p><b>Görevi nedir?</b> {@link Order} sınıfının hangi durumlarda olabileceğini
 * tip güvenli şekilde ifade etmek. String yerine enum kullanmak, geçersiz durumları
 * derleme zamanında engeller.</p>
 *
 * <p><b>Geçerli geçişler:</b> {@code CREATED → CONFIRMED} (başka geçiş yok).</p>
 */
public enum OrderStatus {
    /** Sipariş yeni oluşturuldu; onaylanabilir. */
    CREATED,
    /** Sipariş onaylandı; tekrar onaylanamaz. */
    CONFIRMED
}
