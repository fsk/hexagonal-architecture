package com.example.order;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * <h2>Hexagonal Architecture — Uygulama giriş noktası</h2>
 *
 * <p><b>Bu sınıf nedir?</b> Spring Boot uygulamasını başlatan {@code main} sınıfı.
 * Hexagonal katmanlarından hiçbirine ait değildir; framework bootstrap görevi görür.</p>
 *
 * <p><b>Ne yapmaz?</b> İş mantığı, use case veya veritabanı işlemi içermez.</p>
 *
 * <p><b>Component scan:</b> {@code com.example.order} altındaki {@code @Service},
 * {@code @RestController} ve Spring Data repository'leri otomatik bean olur.
 * {@code domain} paketi hâlâ Spring bilmez; {@code application} yalnızca DI için {@code @Service} kullanır.</p>
 */
@SpringBootApplication
public class OrderApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderApplication.class, args);
    }
}
