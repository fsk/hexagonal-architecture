# Hexagonal Architecture — Soru Cevap

## 1. Port nedir?

**Port**, uygulamanın çekirdeğinin (Domain + Application) dış dünyayla konuştuğu **sözleşmedir** (genelde bir Java `interface`). İş mantığının *ne istediğini* tanımlar; *nasıl yapıldığını* bilmez.

- **Inbound (driving) port:** Dışarıdan uygulamaya gelen çağrı — örn. `CreateOrderUseCase`
- **Outbound (driven) port:** Uygulamanın dışarıya yaptığı çağrı — örn. `OrderRepository`

## 2. Adapter nedir?

**Adapter**, bir port'u **somut teknolojiyle** uygulayan sınıftır. Port'un sözleşmesini HTTP, bellek, veritabanı, mesaj kuyruğu gibi bir mekanizmaya bağlar.

Örnekler bu projede: `OrderController` (HTTP), `InMemoryOrderRepository` (bellek).

## 3. Driving Adapter nedir?

**Driving (inbound) adapter**, sistemi **dışarıdan tetikleyen** giriş noktasıdır. Kullanıcı, REST istemcisi veya test kodu uygulamayı çağırır; adapter bu çağrıyı Use Case'e iletir.

Bu projede: `OrderController` — HTTP POST → `CreateOrderUseCase` / `ConfirmOrderUseCase`.

## 4. Driven Adapter nedir?

**Driven (outbound) adapter**, uygulamanın **dış sistemlere ihtiyaç duyduğu** çıkış noktasıdır. Çekirdek bir port tanımlar; adapter bu port'u veritabanı, dosya, API vb. ile gerçekleştirir.

Bu projede: `InMemoryOrderRepository` — `OrderRepository` port'unu bellekte uygular.

## 5. Domain Model nedir?

**Domain model**, iş probleminin **kendi dilindeki** nesneleridir (`Order`, `OrderStatus`). Durum geçişleri ve kurallar (`confirm()` sadece CREATED iken) burada yaşar. Framework, veritabanı veya HTTP bilgisi içermez.

## 6. Use Case nedir?

**Use Case**, kullanıcının veya sistemin yapmak istediği **tek bir anlamlı senaryodur** (ör. "sipariş oluştur", "siparişi onayla"). Application katmanında tanımlanır; Domain'i orkestra eder, kuralları Domain'e bırakır.

Bu projede: `CreateOrderService`, `ConfirmOrderService`.

## 7. Neden OrderRepository interface olarak yazıldı?

Çünkü Application katmanı siparişin **saklanması gerektiğini** bilir ama **bellek mi PostgreSQL mi** bilmemelidir. Interface = outbound port; böylece çekirdek depolama teknolojisinden bağımsız kalır ve testte sahte (fake) repository takılabilir.

## 8. Neden OrderService doğrudan InMemoryOrderRepository kullanmıyor?

Doğrudan `InMemoryOrderRepository` kullanmak Application'ı **somut adapter'a** bağımlı kılar. Hexagonal'da bağımlılık **içe** doğrudur: Application yalnızca `OrderRepository` port'una bağlanır; hangi adapter'ın takılacağına `ApplicationConfig` (composition root) karar verir. PostgreSQL'e geçince Use Case sınıfları değişmez.

## 9. PostgreSQL'e geçersek hangi dosyalar değişir?

| Dosya | Değişir mi? | Açıklama |
|--------|-------------|----------|
| `domain/*` | Hayır | İş kuralları aynı |
| `application/*` (Use Case, port) | Hayır | `OrderRepository` interface aynı kalır |
| `adapter/in/web/OrderController` | Hayır | HTTP katmanı aynı |
| `adapter/out/persistence/InMemoryOrderRepository` | İsteğe bağlı | Kaldırılır veya test için kalır |
| **Yeni:** `JpaOrderRepository` | Evet | Yeni driven adapter |
| **Yeni:** JPA entity (isteğe bağlı) | Evet | Domain'den ayrı persistence modeli önerilir |
| `adapter/config/ApplicationConfig` | Evet | Bean: `InMemory` → `Jpa` |
| `pom.xml` | Evet | `spring-boot-starter-data-jpa`, PostgreSQL driver |
| `application.properties` | Evet | JDBC URL, kullanıcı, şifre |

Özet: **Çekirdek (domain + application) dokunulmaz**; sadece **yeni outbound adapter** ve **bağlama (config + pom)** değişir.

## 10. RabbitMQ eklersek hangi katmana eklenir?

RabbitMQ bir **dış sistem**dir; **adapter** katmanına girer:

- **Mesaj dinleyerek** sipariş oluşturma/onaylama tetikleniyorsa → **driving adapter** (`adapter/in/messaging/...`) — listener, Use Case'i çağırır.
- **Sipariş onaylandığında** başka servise olay gönderiliyorsa → **driven adapter** (`adapter/out/messaging/...`) — Application'da örn. `OrderEventPublisher` **port**'u tanımlanır, RabbitMQ adapter bu port'u uygular.

Domain ve Application iş kurallarını bilir; "mesajı RabbitMQ'ya nasıl yazarım" bilgisi adapter'da kalır.
