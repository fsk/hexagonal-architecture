# Hexagonal Architecture (Ports and Adapters) — Kapsamlı Eğitim Dokümanı

> **Hedef okuyucu:** Java / Spring Boot geliştiricisi  
> **Amaç:** Hexagonal Architecture'ı gerçekten anlamak — sadece klasör yapısı kopyalamak değil.  
> **Referans proje:** Bu repodaki minimal Order sistemi (`domain` → `application` → `adapter`)

---

## İçindekiler

1. [Problem — Neden Hexagonal?](#bölüm-1--problem)
2. [Hexagonal Architecture Nedir?](#bölüm-2--hexagonal-architecture-nedir)
3. [Domain Model](#bölüm-3--domain-model)
4. [Port Kavramı](#bölüm-4--port-kavramı)
5. [Adapter Kavramı](#bölüm-5--adapter-kavramı)
6. [Tam Sipariş Sistemi Örneği](#bölüm-6--tam-bir-sipariş-sistemi-örneği)
7. [Adım Adım Request Akışı](#bölüm-7--adım-adım-request-akışı)
8. [PostgreSQL → MongoDB Senaryosu](#bölüm-8--postgresqli-mongodb-ile-değiştirme-senaryosu)
9. [RabbitMQ ve Kafka Senaryosu](#bölüm-9--rabbitmq-ve-kafka-senaryosu)
10. [Test Yazma](#bölüm-10--test-yazma)
11. [Gerçek Hayat Projelerinde Kullanımı](#bölüm-11--gerçek-hayat-projelerinde-kullanımı)
12. [Hexagonal vs Katmanlı Mimari](#bölüm-12--hexagonal-vs-katmanlı-mimari)
13. [Sık Yapılan Hatalar](#bölüm-13--sık-yapılan-hatalar)
14. [Özet — Tek Sayfada Hexagonal](#bölüm-14--benim-için-özet)

---

# Bölüm 1 — Problem

## Klasik Spring Boot yapısı

Çoğu Spring Boot projesi şu üç katmandan oluşur:

```
┌──────────────────────────────────────────────────────────────┐
│                        HTTP / REST                           │
└──────────────────────────────┬───────────────────────────────┘
                               │
                    ┌──────────▼──────────┐
                    │     Controller      │  ← @RestController
                    │  (HTTP istekleri)   │
                    └──────────┬──────────┘
                               │
                    ┌──────────▼──────────┐
                    │      Service        │  ← @Service
                    │  (iş mantığı?)      │
                    └──────────┬──────────┘
                               │
                    ┌──────────▼──────────┐
                    │    Repository       │  ← JpaRepository
                    │  (veritabanı)       │
                    └──────────┬──────────┘
                               │
                    ┌──────────▼──────────┐
                    │     PostgreSQL      │
                    └─────────────────────┘
```

Bu yapı küçük projelerde işe yarar. Ancak proje büyüdükçe **katmanlar arası sınırlar bulanıklaşır** ve mimari amacı olan "ayrım" kaybolur.

## Bu yapının problemleri

### 1. Sıkı bağlılık (Tight Coupling)

```java
@Service
public class OrderService {

    private final OrderJpaRepository repository;  // somut sınıfa bağımlı

    public OrderEntity confirmOrder(Long id) {
        OrderEntity entity = repository.findById(id).orElseThrow();
        if (entity.getStatus().equals("CONFIRMED")) {
            throw new RuntimeException("Zaten onaylı");
        }
        entity.setStatus("CONFIRMED");
        return repository.save(entity);
    }
}
```

Service doğrudan `OrderJpaRepository`'ye bağlı. Veritabanını değiştirmek = Service'i de değiştirmek anlamına gelir.

```
OrderService ──────────► OrderJpaRepository ──────────► PostgreSQL
     │                         │
     └─────── sıkı bağ ────────┘
```

### 2. Test zorlukları

Service test etmek için genelde:

- Spring context ayağa kaldırmak (`@SpringBootTest`)
- Gerçek veya Testcontainers PostgreSQL
- MockMvc ile HTTP

Unit test basit olmalıydı; klasik yapıda **her test entegrasyon testine** dönüşür.

### 3. Teknoloji bağımlılığı

| Katman | Sık görülen bağımlılık |
|--------|------------------------|
| Controller | Spring Web, Jackson |
| Service | Spring `@Transactional`, `@Autowired` |
| Repository | Spring Data JPA, Hibernate |
| Entity | `@Entity`, `@Column`, `@ManyToOne` |

İş kuralı (`CONFIRMED sipariş tekrar confirm edilemez`) JPA entity'sinin içine gömülür. **Domain, veritabanı şemasına bağımlı hale gelir.**

### 4. Business logic'in framework'lere bağımlı hale gelmesi

```java
@Entity
@Table(name = "orders")
public class OrderEntity {

    @Id
    @GeneratedValue
    private Long id;

    @Column(name = "status")
    private String status;

    // İş kuralı burada mı? Yoksa Service'te mi? Her ikisinde de mi?
}
```

Soru: `OrderEntity` bir **domain model** mi, yoksa **veritabanı satırı** mı? Klasik yapıda ikisi karışır.

## Problem özeti

```
┌─────────────────────────────────────────────────────────┐
│  Klasik yapının temel sorunu:                           │
│                                                         │
│  "İş mantığı" ile "Teknoloji detayı" aynı yerde yaşıyor │
└─────────────────────────────────────────────────────────┘
```

Hexagonal Architecture bu sorunu **bağımlılık yönünü tersine çevirerek** çözmeyi hedefler:

> Dış dünya, iş mantığına uyum sağlar — iş mantığı dış dünyaya uyum sağlamaz.

---

# Bölüm 2 — Hexagonal Architecture Nedir?

## Temel amaç

**Business logic teknoloji bağımsız olmalıdır.**

Yani:

- HTTP mi, gRPC mi, RabbitMQ mu? → İş mantığı umursamaz.
- PostgreSQL mi, MongoDB mi, bellek mi? → İş mantığı umursamaz.
- Stripe mı, iyzico mu? → İş mantığı umursamaz.

İş mantığı yalnızca **kendi kurallarını** bilir: sipariş nasıl oluşur, ne zaman onaylanır, ne zaman iptal edilir.

## Alistair Cockburn'un yaklaşımı

2005'te Alistair Cockburn **Hexagonal Architecture** (Ports and Adapters) kavramını tanımladı. Temel fikirler:

1. **Uygulama çekirdeği** (domain + use case'ler) merkezdedir.
2. Çekirdek, dış dünyayla **port** adlı arayüzler üzerinden konuşur.
3. Her port'un **adapter** adlı somut uygulamaları vardır.
4. Adapter'lar değişebilir; çekirdek sabit kalır.

```
                    ┌─────────────────────────────────┐
   REST API ───────►│                                 │
   RabbitMQ ───────►│         APPLICATION             │
   CLI / Test ─────►│         + DOMAIN                │──────► PostgreSQL
                    │         (Hexagon)               │──────► RabbitMQ
   gRPC ───────────►│                                 │──────► Stripe API
                    └─────────────────────────────────┘
                           ▲                    ▲
                           │                    │
                      Primary Adapters     Secondary Adapters
                      (Driving / Inbound)    (Driven / Outbound)
```

## Hexagon şekli neden kullanıldı?

Cockburn'un hexagon seçmesinin pratik nedeni:

> **Her kenara farklı bir adapter takılabilir.**

```
              REST API
                 │
                 ▼
    ┌────────────────────────┐
    │                        │
CLI │      HEXAGON           │ PostgreSQL
    │   (Business Core)      │
    │                        │
    └────────────────────────┘
         ▲            ▲
         │            │
    RabbitMQ      Stripe API
```

- Üst kenar: REST
- Sol kenar: CLI veya test
- Sağ kenar: veritabanı
- Alt kenar: mesaj kuyruğu veya ödeme gateway'i

Şekil sembolik; önemli olan **çoklu giriş/çıkış noktası** fikri. Uygulamanız aynı çekirdekle hem HTTP'den hem mesaj kuyruğundan tetiklenebilir.

## Bağımlılık kuralı (en kritik kural)

```
        adapter ──────► application ──────► domain
           │                  │
           │                  └──► port (interface)
           │
           └── port'u implement eder
```

**Ok yönü her zaman içe doğrudur.** Domain hiçbir şeye bağımlı değildir.

---

# Bölüm 3 — Domain Model

## Domain Model nedir?

**Domain model**, iş probleminin kendi dilindeki nesneleridir.

E-ticarette: `Order`, `OrderLine`, `Money`, `OrderStatus`  
Bankacılıkta: `Account`, `Transfer`, `IBAN`

Domain model:

- Framework bilmez (`@Entity` yok)
- HTTP bilmez
- Veritabanı bilmez
- **İş kurallarını taşır**

Bu repodaki örnek:

```java
public class Order {

    private final UUID id;
    private OrderStatus status;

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
```

Kural (`confirm` koşulları) **Order'ın içinde**. Service'te değil, Controller'da değil.

## Entity ile farkı nedir?

| Kavram | Anlam | Nerede yaşar |
|--------|-------|--------------|
| **Domain Model** | İş varlığı, kuralları taşır | `domain/` paketi |
| **Entity (JPA)** | Veritabanı tablosunun Java karşılığı | `adapter/out/persistence/` |

```
Domain Model (Order)          JPA Entity (OrderEntity)
─────────────────────         ────────────────────────
confirm() var                 @Column, @Table var
@Entity YOK                   confirm() YOK (genelde)
İş dili                       DB şeması dili
```

Hexagonal'da ideal: **ikisi ayrı sınıflar**. Adapter, domain ↔ entity dönüşümünü yapar.

```
Order (domain)  ◄──map──►  OrderEntity (JPA)  ◄──►  orders tablosu
```

## Anemic Domain Model nedir?

**Anemic (soluk) domain model:** Sınıflar sadece veri taşır; davranış yoktur.

```java
// KÖTÜ — Anemic Domain Model
@Getter
@Setter
public class Order {
    private UUID id;
    private OrderStatus status;
}

// Kurallar başka yerde:
@Service
public class OrderService {
    public void confirm(Order order) {
        if (order.getStatus() == CONFIRMED) throw ...;
        order.setStatus(CONFIRMED);
    }
}
```

Problem: İş kuralları `Service`'e dağılır. 10 farklı service aynı kuralı tekrar yazar veya birbirini bypass eder.

```
┌──────────────┐     ┌──────────────┐     ┌──────────────┐
│ OrderService │     │ AdminService │     │ BatchService │
│ confirm()    │     │ confirm()    │     │ confirm()    │
└──────────────┘     └──────────────┘     └──────────────┘
        │                    │                    │
        └────────────────────┼────────────────────┘
                             ▼
                    Kurallar her yerde tekrarlanır
```

## Rich Domain Model nedir?

**Rich (zengin) domain model:** Nesne hem veriyi hem davranışı taşır.

```java
// İYİ — Rich Domain Model
public class Order {

    public void confirm() {
        // kural burada, tek yerde
    }

    public void cancel() {
        // iptal kuralı burada
    }
}
```

Use case yalnızca **orkestra eder**:

```java
public Order execute(UUID id) {
    Order order = repository.findById(id).orElseThrow();
    order.confirm();           // kural domain'de
    return repository.save(order);
}
```

## Business Rule (İş Kuralı) nedir?

İş kuralı, işin **her zaman geçerli olması gereken koşuludur**:

| Örnek kural | Nerede olmalı |
|-------------|----------------|
| CREATED sipariş confirm edilebilir | `Order.confirm()` |
| CONFIRMED sipariş tekrar confirm edilemez | `Order.confirm()` |
| CONFIRMED sipariş iptal edilemez | `Order.cancel()` |
| Sipariş tutarı sıfırdan büyük olmalı | `Order.create()` veya `Money` value object |

```
┌─────────────────────────────────────────────┐
│  Business Rule = Domain'in sorumluluğu    │
│  Orkestrasyon   = Application'ın görevi  │
│  HTTP / DB      = Adapter'ın görevi       │
└─────────────────────────────────────────────┘
```

---

# Bölüm 4 — Port Kavramı

## Port nedir?

**Port**, uygulama çekirdeğinin dış dünyayla konuştuğu **sözleşmedir** — genelde bir Java `interface`.

Port şunu tanımlar: **"Ne istiyorum?"**  
Port şunu tanımlamaz: **"Nasıl yapılır?"**

```
┌──────────────────────────────────────────┐
│              APPLICATION                 │
│                                          │
│   CreateOrderUseCase  ◄── Primary Port   │
│   OrderRepository     ◄── Secondary Port │
│                                          │
└──────────────────────────────────────────┘
```

## Interface neden kullanılır?

1. **Bağımlılık tersine çevirme (DIP):** Application somut sınıfa değil, sözleşmeye bağlanır.
2. **Değiştirilebilirlik:** Bugün bellek, yarın PostgreSQL — interface aynı kalır.
3. **Test edilebilirlik:** Testte sahte (fake) implementasyon takılır.

```java
// Application sadece bunu bilir:
public interface OrderRepository {
    Order save(Order order);
    Optional<Order> findById(UUID id);
}

// Bellek mi, PostgreSQL mi? Application umursamaz.
```

## Port'ların görevi

| Görev | Açıklama |
|-------|----------|
| Sınır çizmek | Çekirdek ile dış dünya arasında net sözleşme |
| Teknoloji gizlemek | JDBC, Mongo driver, HTTP client detayı gizlenir |
| Test kolaylığı | Fake adapter ile izole test |

## Primary Port (Driving / Inbound Port)

**Dış dünya → Uygulama** yönünde. Dışarıdan gelen isteği tanımlar.

"Benim uygulamam şu işlemleri sunar" der.

### Örnek: CreateOrderUseCase

```java
public interface CreateOrderUseCase {
    Order execute();
}
```

Kim çağırır?

- REST Controller (HTTP)
- RabbitMQ Consumer (mesaj)
- JUnit testi (doğrudan)

Hepsi aynı port'a bağlanır:

```
REST Controller ──────┐
RabbitMQ Consumer ──────┼──► CreateOrderUseCase
Unit Test ──────────────┘
```

### Örnek: ConfirmOrderUseCase

```java
public interface ConfirmOrderUseCase {
    Order execute(UUID orderId);
}
```

## Secondary Port (Driven / Outbound Port)

**Uygulama → Dış dünya** yönünde. Uygulamanın dışarıdan ihtiyaç duyduğu yeteneği tanımlar.

"Benim uygulamam şunlara ihtiyaç duyar" der.

### Örnek: OrderRepository

```java
public interface OrderRepository {
    Order save(Order order);
    Optional<Order> findById(UUID id);
}
```

Application "siparişi sakla" der; PostgreSQL mi MongoDB mi bilmez.

### Örnek: PaymentGateway

```java
public interface PaymentGateway {
    PaymentResult charge(Money amount, PaymentMethod method);
}
```

Use case ödeme ister; Stripe mı, iyzico mu adapter karar verir.

### Örnek: NotificationSender

```java
public interface NotificationSender {
    void sendOrderConfirmed(UUID orderId, String email);
}
```

Use case bildirim ister; e-posta mı SMS mi bilmez.

## Primary vs Secondary — görsel özet

```
  DIŞ DÜNYA                              DIŞ DÜNYA
      │                                      ▲
      │ Primary Port                         │ Secondary Port
      ▼                                      │
┌─────────────────────────────────────────────────┐
│                                                 │
│              APPLICATION + DOMAIN               │
│                    (Hexagon)                    │
│                                                 │
└─────────────────────────────────────────────────┘

Primary:   "Bana sipariş oluştur" (dışarıdan gelen komut)
Secondary: "Siparişi kaydet"       (dışarıya giden ihtiyaç)
```

---

# Bölüm 5 — Adapter Kavramı

## Adapter nedir?

**Adapter**, bir port'u **somut teknolojiyle** uygulayan sınıftır.

```
Port (interface)  ◄──implements──  Adapter (somut sınıf)
```

Port = priz standardı  
Adapter = prize takılan cihaz

## Primary Adapter (Driving / Inbound)

Sistemi **dışarıdan tetikler**. Dış protokolü → use case çağrısına çevirir.

### REST Controller

```java
@RestController
@RequestMapping("/orders")
public class OrderController {

    private final CreateOrderUseCase createOrderUseCase;

    @PostMapping
    public OrderResponse create() {
        return OrderResponse.from(createOrderUseCase.execute());
    }
}
```

HTTP JSON → Java method. İş kuralı yok.

### RabbitMQ Consumer

```java
@Component
public class OrderMessageListener {

    private final CreateOrderUseCase createOrderUseCase;

    @RabbitListener(queues = "order.create")
    public void onMessage(CreateOrderCommand cmd) {
        createOrderUseCase.execute();
    }
}
```

Aynı use case, farklı giriş noktası.

### Kafka Consumer

```java
@KafkaListener(topics = "orders")
public void consume(ConsumerRecord<String, OrderEvent> record) {
    confirmOrderUseCase.execute(record.value().orderId());
}
```

## Secondary Adapter (Driven / Outbound)

Uygulamanın **dış sistemlere erişimini** sağlar. Port'u implement eder.

### PostgreSQL Repository

```java
public class JpaOrderRepository implements OrderRepository {

    private final OrderJpaRepository jpa;

    @Override
    public Order save(Order order) {
        OrderEntity entity = toEntity(order);
        return toDomain(jpa.save(entity));
    }
}
```

Domain ↔ Entity dönüşümü burada.

### MongoDB Repository

```java
public class MongoOrderRepository implements OrderRepository {

    private final MongoTemplate mongo;

    @Override
    public Order save(Order order) {
        OrderDocument doc = toDocument(order);
        mongo.save(doc);
        return order;
    }
}
```

Aynı `OrderRepository` port'u, farklı teknoloji.

### Stripe Client

```java
public class StripePaymentGateway implements PaymentGateway {

    @Override
    public PaymentResult charge(Money amount, PaymentMethod method) {
        // Stripe SDK çağrısı
    }
}
```

### Mail Sender

```java
public class SmtpNotificationSender implements NotificationSender {

    @Override
    public void sendOrderConfirmed(UUID orderId, String email) {
        // JavaMail / SendGrid
    }
}
```

## Adapter haritası

```
PRIMARY (Driving)                    SECONDARY (Driven)
─────────────────                    ──────────────────
REST Controller                      PostgreSQL Repository
GraphQL Resolver                     MongoDB Repository
RabbitMQ Consumer                    Redis Cache
Kafka Consumer                       Stripe Client
CLI Command                          Mail Sender
Scheduled Job                        S3 File Storage
JUnit Test (doğrudan use case)       RabbitMQ Publisher
```

---

# Bölüm 6 — Tam Bir Sipariş Sistemi Örneği

## Senaryo

| Use Case | Açıklama | Domain kuralı |
|----------|----------|---------------|
| Sipariş oluştur | Yeni sipariş CREATED durumunda | `Order.create()` |
| Sipariş onayla | CREATED → CONFIRMED | `Order.confirm()` |
| Sipariş iptal et | CREATED → CANCELLED | `Order.cancel()` |

## Katman ayrımı

```
┌─────────────────────────────────────────────────────────────┐
│ DOMAIN                                                      │
│   Order, OrderStatus                                        │
│   confirm(), cancel() — iş kuralları                        │
└─────────────────────────────────────────────────────────────┘
                              ▲
                              │
┌─────────────────────────────────────────────────────────────┐
│ APPLICATION                                                 │
│   CreateOrderUseCase, ConfirmOrderUseCase, CancelOrderUseCase│
│   CreateOrderService, ConfirmOrderService, ...              │
│   OrderRepository (port), OrderEventPublisher (port)       │
└─────────────────────────────────────────────────────────────┘
           ▲                                    │
           │                                    ▼
┌──────────────────────┐              ┌──────────────────────┐
│ ADAPTER (in)         │              │ ADAPTER (out)        │
│ OrderController      │              │ InMemoryOrderRepo    │
│ OrderMessageListener │              │ RabbitOrderPublisher │
└──────────────────────┘              └──────────────────────┘
```

## Dosya yapısı

```
src/main/java/com/example/order/
│
├── OrderApplication.java                 ← Spring bootstrap
│
├── domain/                               ← DOMAIN (saf Java)
│   ├── Order.java
│   └── OrderStatus.java                  ← CREATED, CONFIRMED, CANCELLED
│
├── application/                          ← APPLICATION
│   ├── CreateOrderUseCase.java           ← Primary Port
│   ├── ConfirmOrderUseCase.java          ← Primary Port
│   ├── CancelOrderUseCase.java           ← Primary Port
│   ├── CreateOrderService.java           ← Use Case impl
│   ├── ConfirmOrderService.java
│   ├── CancelOrderService.java
│   └── port/
│       ├── OrderRepository.java          ← Secondary Port
│       └── OrderEventPublisher.java      ← Secondary Port (opsiyonel)
│
└── adapter/
    ├── in/                               ← PRIMARY ADAPTERS
    │   └── web/
    │       └── OrderController.java
    │
    ├── out/                              ← SECONDARY ADAPTERS
    │   └── persistence/
    │       └── InMemoryOrderRepository.java
    │
    └── config/
        └── ApplicationConfig.java        ← Composition Root (bean wiring)
```

## CancelOrderUseCase — genişletme örneği

Domain'e eklenecek kural:

```java
public void cancel() {
    if (status == OrderStatus.CONFIRMED) {
        throw new IllegalStateException("Onaylanmış sipariş iptal edilemez");
    }
    if (status == OrderStatus.CANCELLED) {
        throw new IllegalStateException("Sipariş zaten iptal edilmiş");
    }
    this.status = OrderStatus.CANCELLED;
}
```

Application:

```java
public class CancelOrderService implements CancelOrderUseCase {

    private final OrderRepository orderRepository;

    @Override
    public Order execute(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Sipariş bulunamadı"));
        order.cancel();
        return orderRepository.save(order);
    }
}
```

Yeni bir use case eklemek = yeni port + yeni service + controller endpoint + config bean. **Domain ve mevcut use case'ler etkilenmez.**

---

# Bölüm 7 — Adım Adım Request Akışı

## Senaryo: POST /orders/{id}/confirm

### Akış diyagramı

```
  Client
    │
    │  HTTP POST /orders/abc-123/confirm
    ▼
┌─────────────────┐
│ OrderController │  ← ADAPTER (in / driving)
└────────┬────────┘
         │ confirmOrderUseCase.execute(id)
         ▼
┌─────────────────┐
│ ConfirmOrder    │  ← APPLICATION (use case)
│ Service         │
└────────┬────────┘
         │
    ┌────┴────┐
    │         │
    ▼         ▼
┌────────┐  ┌──────────────────┐
│ Order  │  │ OrderRepository  │  ← PORT (interface)
│.confirm│  │ .findById()      │
│()      │  │ .save()          │
└────────┘  └────────┬─────────┘
  DOMAIN             │
                     ▼
           ┌─────────────────────┐
           │ InMemoryOrderRepo   │  ← ADAPTER (out / driven)
           │ veya JpaOrderRepo   │
           └─────────┬───────────┘
                     │
                     ▼
              ┌─────────────┐
              │  Database   │
              │  (veya Map) │
              └─────────────┘
```

### Adım adım açıklama

| Adım | Bileşen | Ne yapar? |
|------|---------|-----------|
| 1 | **HTTP Request** | Client onay isteği gönderir |
| 2 | **OrderController** | URL'den `id` alır, DTO'ya çevirir, use case çağırır. İş kuralı bilmez |
| 3 | **ConfirmOrderUseCase** | Senaryoyu başlatır: bul → confirm → kaydet |
| 4 | **OrderRepository (port)** | "Siparişi bul" ve "kaydet" sözleşmesi |
| 5 | **InMemoryOrderRepository** | Port'u bellekte (veya DB'de) uygular |
| 6 | **Order.confirm()** | İş kuralı: CREATED mi? CONFIRMED mi? Karar domain'de |
| 7 | **Response** | Controller domain nesnesini JSON'a çevirip döner |

### Kod akışı (pseudo)

```
1. POST /orders/abc-123/confirm
2. OrderController.confirm("abc-123")
3.   → confirmOrderUseCase.execute(uuid)
4.     → orderRepository.findById(uuid)        // port
5.       → inMemoryRepo.findById(uuid)          // adapter
6.     → order.confirm()                          // domain kuralı
7.     → orderRepository.save(order)             // port
8.       → inMemoryRepo.save(order)              // adapter
9.   ← Order döner
10. Controller → OrderResponse JSON
```

### Hata durumu

```
order.confirm() → IllegalStateException("Sipariş zaten onaylanmış")
       │
       ▼
Use Case exception fırlatır
       │
       ▼
Controller / @ControllerAdvice → HTTP 409 Conflict
```

Hata sınıfları da mümkünse domain'de tanımlanır (`OrderAlreadyConfirmedException`); HTTP status mapping adapter'da kalır.

---

# Bölüm 8 — PostgreSQL'i MongoDB ile Değiştirme Senaryosu

## Başlangıç: PostgreSQL adapter

```
                    ConfirmOrderUseCase
                           │
                           ▼
                  OrderRepository (port)
                           │
                           ▼
                 ┌─────────────────────┐
                 │ JpaOrderRepository  │  ← ADAPTER
                 └─────────┬───────────┘
                           │
                           ▼
                    OrderEntity (JPA)
                           │
                           ▼
                      PostgreSQL
```

### PostgreSQL ile dosya yapısı

```
adapter/out/persistence/
├── JpaOrderRepository.java       ← OrderRepository implement
├── OrderEntity.java              ← JPA entity (domain'den AYRI)
└── OrderJpaRepository.java       ← Spring Data interface

adapter/config/
└── ApplicationConfig.java        ← return new JpaOrderRepository(...)
```

## Değişim: MongoDB adapter

```
                    ConfirmOrderUseCase
                           │
                           ▼
                  OrderRepository (port)    ← AYNI INTERFACE
                           │
                           ▼
                 ┌─────────────────────┐
                 │ MongoOrderRepository│  ← YENİ ADAPTER
                 └─────────┬───────────┘
                           │
                           ▼
                    OrderDocument
                           │
                           ▼
                        MongoDB
```

## Hangi dosyalar değişir / değişmez?

```
DEĞİŞMEZ                          DEĞİŞİR / EKLENİR
────────                          ─────────────────
domain/Order.java                 adapter/out/persistence/MongoOrderRepository.java (YENİ)
domain/OrderStatus.java           adapter/out/persistence/OrderDocument.java (YENİ)
application/*UseCase.java         adapter/config/ApplicationConfig.java
application/*Service.java         pom.xml (mongo dependency)
application/port/OrderRepository  application.properties (mongo URI)
adapter/in/web/OrderController    adapter/out/persistence/Jpa* (SİLİNEBİLİR)
```

### Görsel karşılaştırma

```
ÖNCE (PostgreSQL):                    SONRA (MongoDB):

Application                           Application
    │                                     │
    ▼                                     ▼
OrderRepository                       OrderRepository  ← aynı port
    │                                     │
    ▼                                     ▼
JpaOrderRepository                    MongoOrderRepository  ← sadece adapter değişti
    │                                     │
    ▼                                     ▼
PostgreSQL                            MongoDB
```

**Use case satırı bile değişmez.** Bu hexagonal'ın asıl kazancıdır.

---

# Bölüm 9 — RabbitMQ ve Kafka Senaryosu

## Senaryo: OrderCreatedEvent yayınlama

Sipariş oluşturulunca diğer servislere haber ver:

```
Sipariş oluştu → OrderCreatedEvent → [Billing Service, Notification Service, ...]
```

## Hexagonal yaklaşım

### 1. Port tanımla (application katmanında)

```java
// Secondary Port
public interface OrderEventPublisher {
    void publishOrderCreated(Order order);
}
```

Use case:

```java
public Order execute() {
    Order order = Order.create();
    order = orderRepository.save(order);
    orderEventPublisher.publishOrderCreated(order);  // port çağrısı
    return order;
}
```

Use case RabbitMQ mu Kafka mı bilmez.

### 2a. RabbitMQ Adapter

```
CreateOrderService
        │
        ▼
OrderEventPublisher (port)
        │
        ▼
┌───────────────────────────┐
│ RabbitOrderEventPublisher │  ← ADAPTER (out)
│                           │
│ rabbitTemplate.convertAnd │
│ Send("order.created", evt)│
└─────────────┬─────────────┘
              │
              ▼
         RabbitMQ Exchange
              │
     ┌────────┼────────┐
     ▼        ▼        ▼
 Billing  Notification Analytics
```

```java
public class RabbitOrderEventPublisher implements OrderEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Override
    public void publishOrderCreated(Order order) {
        OrderCreatedEvent event = new OrderCreatedEvent(order.getId(), order.getStatus());
        rabbitTemplate.convertAndSend("order.exchange", "order.created", event);
    }
}
```

### 2b. Kafka Adapter (alternatif)

```
CreateOrderService
        │
        ▼
OrderEventPublisher (port)        ← AYNI PORT
        │
        ▼
┌───────────────────────────┐
│ KafkaOrderEventPublisher  │  ← FARKLI ADAPTER
│                           │
│ kafkaTemplate.send(       │
│   "order-created", event) │
└─────────────┬─────────────┘
              │
              ▼
         Kafka Topic
```

```java
public class KafkaOrderEventPublisher implements OrderEventPublisher {

    private final KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate;

    @Override
    public void publishOrderCreated(Order order) {
        OrderCreatedEvent event = new OrderCreatedEvent(order.getId(), order.getStatus());
        kafkaTemplate.send("order-created", event);
    }
}
```

## RabbitMQ → Kafka geçişinde ne değişir?

```
DEĞİŞMEZ:                          DEĞİŞİR:
CreateOrderService                 RabbitOrderEventPublisher → sil
OrderEventPublisher (port)         KafkaOrderEventPublisher → ekle
Order (domain)                     ApplicationConfig (bean değişimi)
OrderController                    pom.xml, application.properties
```

## Hexagonal'ın faydası

```
┌────────────────────────────────────────────────────────────┐
│  Mesaj broker değişimi = adapter değişimi                │
│  İş akışı (sipariş oluştur → event yayınla) = aynı kalır  │
└────────────────────────────────────────────────────────────┘
```

Aynı use case ile:

- Event hiç yayınlanmasın → `NoOpOrderEventPublisher` (test/dev)
- RabbitMQ → production
- Kafka → yüksek hacim

---

# Bölüm 10 — Test Yazma

## Neden kolay?

Hexagonal'da çekirdek **framework'süz** test edilebilir:

```
Unit Test
    │
    ├── Domain: doğrudan Order.confirm() test et
    │
    └── Use Case: fake repository ile ConfirmOrderService test et
                  (Spring yok, DB yok, HTTP yok)
```

## InMemory Repository (zaten bir adapter)

```java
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
```

Test ve geliştirmede gerçek DB gerekmez.

## Fake / Mock Repository

### Fake (tercih edilen — basit implementasyon)

```java
class FakeOrderRepository implements OrderRepository {

    private Order lastSaved;

    @Override
    public Order save(Order order) {
        lastSaved = order;
        return order;
    }

    @Override
    public Optional<Order> findById(UUID id) {
        return Optional.ofNullable(lastSaved);
    }
}
```

### Mock (Mockito ile)

```java
@ExtendWith(MockitoExtension.class)
class ConfirmOrderServiceTest {

    @Mock
    OrderRepository repository;

    @InjectMocks
    ConfirmOrderService service;

    @Test
    void confirm_createdOrder_becomesConfirmed() {
        UUID id = UUID.randomUUID();
        Order order = Order.create();
        when(repository.findById(id)).thenReturn(Optional.of(order));

        Order result = service.execute(id);

        assertThat(result.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        verify(repository).save(order);
    }
}
```

## Domain Unit Test (en hızlı test)

```java
class OrderTest {

    @Test
    void confirm_whenAlreadyConfirmed_throws() {
        Order order = Order.create();
        order.confirm();

        assertThatThrownBy(order::confirm)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("zaten onaylanmış");
    }

    @Test
    void confirm_whenCreated_changesStatus() {
        Order order = Order.create();

        order.confirm();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
    }
}
```

**Milisaniyeler sürer. Spring context yok.**

## Test piramidi — Hexagonal ile

```
                    ┌─────────────┐
                    │  E2E Test   │  ← az (tüm sistem)
                    │  @SpringBoot│
                   ┌┴─────────────┴┐
                   │ Integration   │  ← orta (adapter + gerçek DB)
                   │ Test          │
                  ┌┴───────────────┴┐
                  │   Unit Test     │  ← çok (domain + use case)
                  │   (saf Java)    │
                  └─────────────────┘
```

Hexagonal'ın gücü: **piramidin tabanı çok geniş** — domain ve use case testleri ucuz ve hızlı.

---

# Bölüm 11 — Gerçek Hayat Projelerinde Kullanımı

## Netflix tarzı (yüksek ölçek, çok adapter)

Netflix benzeri sistemlerde:

- **Primary adapters:** REST, gRPC, internal event bus
- **Secondary adapters:** Cassandra, EVCache, S3, Kafka
- **Domain:** İçerik lisans kuralları, izleme geçmişi kuralları

Tek çekirdek; farklı bölgelerde farklı cache/DB adapter'ları takılır.

```
         REST / gRPC
              │
    ┌─────────▼─────────┐
    │  Recommendation   │
    │  Core (Hexagon)   │
    └─────────┬─────────┘
              │
    ┌─────────┼─────────┐
    ▼         ▼         ▼
 Cassandra  Redis    Kafka
 (US-East) (EU)    (events)
```

## Amazon tarzı (e-ticaret, çok bounded context)

Sipariş, ödeme, envanter ayrı servisler — her biri kendi hexagon'u:

```
Order Service          Payment Service
┌───────────┐          ┌───────────┐
│  Domain   │          │  Domain   │
│  + App    │◄─event──►│  + App    │
└─────┬─────┘          └─────┬─────┘
      │                        │
   DynamoDB                 Stripe API
```

Servisler arası iletişim de adapter: `OrderEventPublisher` → SNS/SQS/Kafka.

## Banka projeleri

Bankacılıkta iş kuralları kritik:

- Faiz hesaplama → **domain**
- Regülasyon (KYC) → **domain + use case**
- Core banking API → **secondary adapter**
- SWIFT / EFT → **secondary adapter**

```
Transfer Use Case
      │
      ├── Account (domain) — bakiye yeterli mi?
      ├── AccountRepository (port)
      └── SwiftGateway (port) — dış banka transferi
```

Audit log, transaction isolation — adapter ve infrastructure concern.

## Mikroservis projeleri

Her mikroservis = bir hexagon:

```
┌─────────────────────────────────────────────┐
│  Mikroservis = 1 Hexagon                    │
│                                             │
│  domain + application = servisin beyni      │
│  adapter/in  = API + message consumer       │
│  adapter/out = DB + diğer servis client'ları │
└─────────────────────────────────────────────┘
```

Anti-pattern: Mikroservis içinde yine Controller→Service→Repository karışıklığı.

## DDD projeleri

Hexagonal Architecture ve DDD **iyi complement**:

| DDD kavramı | Hexagonal karşılığı |
|-------------|---------------------|
| Aggregate (`Order`) | Domain model |
| Domain Service | Domain katmanı (nadir) |
| Application Service | Use Case |
| Repository (DDD) | Secondary Port |
| Anti-Corruption Layer | Adapter (dış sistem → domain map) |

DDD'nin Bounded Context'i hexagon sınırına oturur.

---

# Bölüm 12 — Hexagonal vs Katmanlı Mimari

## Katmanlı Mimari (Layered)

```
┌─────────────────────────────────┐
│     Presentation Layer          │  Controller
├─────────────────────────────────┤
│     Business Layer              │  Service
├─────────────────────────────────┤
│     Persistence Layer           │  Repository
└─────────────────────────────────┘

Bağımlılık: üstten alta (genelde)
```

## Hexagonal Mimari

```
        Adapters (in)
              │
              ▼
        Application + Domain  ← merkez
              │
              ▼
        Adapters (out)
```

## Karşılaştırma tablosu

| Kriter | Layered Architecture | Hexagonal Architecture |
|--------|---------------------|------------------------|
| **Öğrenme eğrisi** | Düşük — herkes bilir | Orta — port/adapter kavramı gerekir |
| **Test edilebilirlik** | Orta — Spring context sık gerekir | Yüksek — domain/use case izole test |
| **Bağımlılık yönetimi** | Zayıf — Service → JpaRepository doğrudan | Güçlü — port üzerinden, içe bağımlılık |
| **Framework bağımlılığı** | Yüksek — `@Entity`, `@Service` her yerde | Düşük — framework sadece adapter'da |
| **Teknoloji değişimi** | Zor — Service etkilenir | Kolay — adapter değişir, çekirdek kalır |
| **Mikroservis uyumu** | Orta | Yüksek — her servis kendi hexagon'u |
| **Küçük proje uyumu** | Mükemmel | Fazla yapı olabilir |
| **DDD uyumu** | Zayıf — anemic model riski | Güçlü — rich domain doğal |

## Ne zaman hangisi?

```
Layered:  CRUD admin panel, 5 endpoint, 1 geliştirici, hızlı MVP
Hexagonal: karmaşık iş kuralları, çok adapter, uzun ömürlü sistem, DDD
```

---

# Bölüm 13 — Sık Yapılan Hatalar

## 1. Domain içinde JpaRepository kullanmak

```java
// YANLIŞ
public class Order {
    @Autowired
    OrderJpaRepository repo;  // domain DB biliyor!
}
```

**Neden yanlış:** Domain persistence teknolojisine bağımlı olur. Hexagon çöker.

**Doğru:** `OrderRepository` port'u application'da; JPA adapter'da.

---

## 2. Domain içinde RabbitTemplate kullanmak

```java
// YANLIŞ
public void confirm(RabbitTemplate rabbit) {
    this.status = CONFIRMED;
    rabbit.convertAndSend("order.confirmed", this);
}
```

**Neden yanlış:** Domain mesaj broker biliyor.

**Doğru:** Use case confirm sonrası `OrderEventPublisher.publish()` çağırır.

---

## 3. Domain içinde RestTemplate kullanmak

```java
// YANLIŞ
public void chargePayment(RestTemplate rest) {
    rest.postForObject("https://stripe.com/...", ...);
}
```

**Neden yanlış:** Domain dış API biliyor.

**Doğru:** `PaymentGateway` port'u + `StripePaymentGateway` adapter.

---

## 4. UseCase yerine Service kullanıp her şeyi oraya koymak

```java
// YANLIŞ — God Service
@Service
public class OrderService {
    createOrder() { ... }
    confirmOrder() { ... }
    cancelOrder() { ... }
    sendEmail() { ... }
    generatePdf() { ... }
    calculateTax() { ... }
}
```

**Neden yanlış:** Tek sınıf şişer; sorumluluklar karışır; test zorlaşır.

**Doğru:** Her senaryo = ayrı use case (`CreateOrderService`, `ConfirmOrderService`).

---

## 5. Entity ve Domain ayrımını karıştırmak

```java
// YANLIŞ — JPA entity aynı zamanda domain model
@Entity
public class Order {
    public void confirm() { ... }  // kural var AMA @Entity de var
}
```

**Problem:** DB şeması değişince domain etkilenir. Lazy loading domain'e sızar.

**Doğru:** `Order` (domain) + `OrderEntity` (JPA) + mapper (adapter).

---

## 6. Her şeyi Interface yapmak

```java
// YANLIŞ — anlamsız interface şişmesi
interface OrderFactory { ... }
interface OrderValidator { ... }
interface OrderMapper { ... }
interface OrderHelper { ... }
```

**Neden yanlış:** Port yalnızca **çekirdek ile dış dünya sınırında** olmalı. Her sınıf için interface = gereksiz karmaşıklık.

**Doğru port adayları:**

- Dış sistem erişimi (DB, API, MQ)
- Dışarıdan gelen use case sözleşmesi

**Interface gereksiz:**

- İki domain sınıfı arası
- Private helper'lar
- Sadece bir implementasyonu olacak internal sınıflar

---

# Bölüm 14 — Benim İçin Özet

## Tek sayfada Hexagonal Architecture

### Domain nedir?

İş probleminin saf modeli. Kurallar burada (`Order.confirm()`). Framework, DB, HTTP **yok**.

### Port nedir?

Çekirdeğin dış dünyayla konuştuğu **sözleşme** (interface). Ne istediğini söyler, nasıl yapıldığını bilmez.

- **Primary:** Dışarıdan gelen komut (`CreateOrderUseCase`)
- **Secondary:** Dışarıya giden ihtiyaç (`OrderRepository`)

### Adapter nedir?

Port'u **somut teknolojiyle** uygulayan sınıf.

- **Primary:** REST Controller, RabbitMQ Consumer
- **Secondary:** JpaOrderRepository, StripePaymentGateway

### UseCase nedir?

Tek bir kullanıcı senaryosu. Domain'i orkestra eder; kural yazmaz.

```
" Siparişi bul → confirm() çağır → kaydet "
```

### Hexagonal Architecture'ın amacı nedir?

> **Business logic'i teknoloji bağımsız tutmak.**

Adapter'lar değişir; çekirdek sabit kalır.

### Gerçek projelerde ne zaman kullanılmalı?

**Kullan:**

- Karmaşık iş kuralları (banka, e-ticaret, sigorta)
- Birden fazla giriş noktası (REST + MQ + batch)
- Teknoloji değişimi bekleniyor (DB, broker, ödeme)
- Uzun ömürlü, büyüyen sistem
- DDD ile birlikte
- Yüksek test coverage hedefi

### Ne zaman gereksiz karmaşıklık oluşturur?

**Kullanma (veya sadeleştir):**

- Basit CRUD, 5-10 endpoint
- Tek geliştirici, kısa ömürlü MVP
- İş kuralı neredeyse yok
- Prototip / hackathon

Bu durumda klasik Controller → Service → Repository yeterli.

---

## Son söz — aklında kalması gereken 3 cümle

```
1. Domain iş kurallarını bilir; teknoloji bilmez.

2. Port sözleşmedir; Adapter teknolojidir.

3. Bağımlılık her zaman içe doğru akar: adapter → application → domain
```

---

## Bu repodaki pratik referans

| Kavram | Dosya |
|--------|-------|
| Domain Model | `domain/Order.java` |
| Primary Port | `application/CreateOrderUseCase.java` |
| Secondary Port | `application/port/OrderRepository.java` |
| Use Case Impl | `application/CreateOrderService.java` |
| Primary Adapter | `adapter/in/web/OrderController.java` |
| Secondary Adapter | `adapter/out/persistence/InMemoryOrderRepository.java` |
| Composition Root | `adapter/config/ApplicationConfig.java` |

Kısa soru-cevap için: [`HEXAGONAL_SORULAR.md`](HEXAGONAL_SORULAR.md)

---

*Bu doküman eğitim amaçlıdır. Önce kavramları anla, sonra kendi projene uygula — klasör yapısını kopyalamak yetmez, bağımlılık yönünü doğru tutmak gerekir.*
