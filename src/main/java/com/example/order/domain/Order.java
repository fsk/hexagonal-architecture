package com.example.order.domain;

import lombok.Getter;

import java.util.UUID;

/**
 * <h2>Hexagonal Architecture — Katman: DOMAIN</h2>
 *
 * <p><b>Bu sınıf nedir?</b> Siparişin iş dünyasındaki karşılığıdır (Domain Model / Aggregate).
 * Saf Java sınıfıdır; Spring, JPA, HTTP veya veritabanı bilgisi içermez.</p>
 *
 * <p><b>Ne değildir?</b> Application katmanı değildir, Port değildir, Adapter değildir,
 * JPA Entity değildir.</p>
 *
 * <p><b>Görevi nedir?</b> Siparişle ilgili <b>iş kurallarını</b> bu sınıfın içinde tutmak.
 * "Ne zaman onaylanabilir?", "Ne zaman hata fırlatılır?" gibi soruların cevabı burada aranır —
 * Service veya Controller'da değil.</p>
 *
 * <p><b>İş kuralları (bu projede):</b></p>
 * <ul>
 *   <li>Yeni sipariş {@link OrderStatus#CREATED} durumunda oluşur.</li>
 *   <li>Yalnızca {@link OrderStatus#CREATED} durumundaki sipariş onaylanabilir.</li>
 *   <li>{@link OrderStatus#CONFIRMED} durumundaki sipariş tekrar onaylanamaz.</li>
 * </ul>
 *
 * <p><b>Kim kullanır?</b> Application katmanındaki Use Case'ler ({@code Order.create()},
 * {@code order.confirm()}) bu sınıfı çağırır; kuralları kendileri yazmaz.</p>
 *
 * <p><b>Lombok:</b> Yalnızca {@code @Getter} kullanılır. {@code @Setter} bilinçli olarak
 * yok — durum yalnızca {@code confirm()} gibi domain metodlarıyla değişmelidir (Rich Domain).</p>
 */
@Getter
public class Order {

    private final UUID id;
    private OrderStatus status;

    private Order(UUID id, OrderStatus status) {
        this.id = id;
        this.status = status;
    }

    /**
     * Fabrika metodu: yeni bir sipariş oluşturur.
     * Sipariş her zaman {@link OrderStatus#CREATED} durumunda başlar.
     */
    public static Order create() {
        return new Order(UUID.randomUUID(), OrderStatus.CREATED);
    }

    /**
     * Kalıcı depodan okunan veriyi domain nesnesine dönüştürür.
     * Yalnızca persistence adapter (mapper) tarafından kullanılır; yeni iş kuralı çalıştırmaz.
     */
    public static Order restore(UUID id, OrderStatus status) {
        return new Order(id, status);
    }

    /**
     * Siparişi onaylar (CREATED → CONFIRMED).
     *
     * <p>İş kuralı burada uygulanır; ConfirmOrderService sadece bu metodu çağırır.</p>
     *
     * @throws IllegalStateException sipariş zaten onaylanmışsa veya CREATED durumunda değilse
     */
    public void confirm() {
        if (status == OrderStatus.CONFIRMED) {
            throw new IllegalStateException("Sipariş zaten onaylanmış");
        }
        if (status != OrderStatus.CREATED) {
            throw new IllegalStateException("Sadece CREATED durumundaki sipariş onaylanabilir");
        }
        this.status = OrderStatus.CONFIRMED;
    }
}
