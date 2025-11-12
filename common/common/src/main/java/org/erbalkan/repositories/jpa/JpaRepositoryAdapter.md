# JpaRepositoryAdapter Sınıfı Açıklama

## 🧩 Genel Bakış

Bu sınıfın amacı:
- Veritabanı işlemlerini (CRUD) __bloklamadan (asenkron)__ yapmak,
- JPA’nın `EntityManager` API’sini kullanarak doğrudan SQL yerine ORM seviyesinde işlem yapmak,
- Sonuçları `CompletableFuture` ile döndürmek (non-blocking async API).

## 📦 Sınıf Tanımı

````java
public class JpaRepositoryAdapterAsync<T extends BaseEntity, ID extends Long>
        implements IRepositoryAsync<T, ID> {
````

#### 🧠 Ne demek:

1. `JpaRepositoryAdapterAsync:` Bu sınıfın adı, JPA için bir repository adaptörü (uyarlayıcı).

2. `<T extends BaseEntity, ID extends Long>` → Generic tipler:

    1. `T`: Entity tipi (örneğin `User`, `Product` gibi).
    2. `ID`: Entity’nin birincil anahtar (ID) tipi (Long).

3. `implements IRepositoryAsync<T, ID>` → Bu sınıf, bizim asenkron repository arayüzünü (interface’i) gerçekleştiriyor.

#### ⚙️ Alanlar (Fields)

````java
private final EntityManager entityManager;
private final Class<T> entityClass;
private final ExecutorService executor;
````

#### 🧠 Ne işe yarar:

1. `entityManager`: JPA’nın veritabanıyla konuşmasını sağlayan nesne.

    - Örneğin: `entityManager.persist(...)`, `entityManager.find(...)` gibi işlemler.

2. `entityClass`: Hangi entity ile çalıştığını bilmesi için sınıf türü (`User.class`, `Order.class` vb).

3. `executor`: Asenkron çalışmayı sağlayan thread havuzu.

    - `CompletableFuture` içindeki işler bu havuzda paralel yürür.


## 🚀 Constructor

````java
public JpaRepositoryAdapterAsync(EntityManager entityManager, Class<T> entityClass) {
    this.entityManager = entityManager;
    this.entityClass = entityClass;
    this.executor = Executors.newFixedThreadPool(4);
}
````

#### 🧠 Ne yapıyor:

1. `EntityManager` ve `entityClass` parametrelerini alıyor.

2. `Executors.newFixedThreadPool(4)` → 4 thread’lik bir havuz oluşturur.

    - Yani aynı anda en fazla 4 asenkron işlem yürür.

    - Gerektiğinde artırılabilir (örneğin `newFixedThreadPool(8)`).

## 💾 1️⃣ saveAsync()

````java
@Override
public CompletableFuture<T> saveAsync(T entity) {
    return CompletableFuture.supplyAsync(() -> {
        entityManager.getTransaction().begin();
        try {
            if (entity.getId() == null) { // Yeni kayıt
                entity.setCreatedAt(LocalDateTime.now());
                entityManager.persist(entity);
                entityManager.getTransaction().commit();
                return entity;
            } else { // Güncelleme
                entity.setUpdatedAt(LocalDateTime.now());
                T mergedEntity = entityManager.merge(entity);
                entityManager.getTransaction().commit();
                return mergedEntity;
            }
        } catch (Exception e) {
            entityManager.getTransaction().rollback();
            throw new RuntimeException(e);
        }
    }, executor);
}
````

#### 📘 Ne yapar adım adım:

1. `CompletableFuture.supplyAsync(...)` → Bu bloğun içindeki kod ayrı bir thread’de çalışır.

2. `entityManager.getTransaction().begin();` → JPA işlemi başlatılır (SQL transaction).

3. `if (entity.getId() == null)` →

    - Eğer ID yoksa → yeni kayıt (`INSERT`).

    - Varsa → mevcut kaydı güncelle (`UPDATE`).

4. `entityManager.persist(entity);` → Yeni entity veritabanına eklenir.

5. `entityManager.merge(entity);` → Güncelleme yapar.

6. `commit()` → Transaction başarıyla tamamlanır (değişiklikler DB’ye yansır).

7. `rollback()` → Eğer hata olursa, yapılan işlemler geri alınır.

🧠 Önemli:

- Bu metot `CompletableFuture<T>` döner.

- Çağıran kod `future.thenAccept(...)` veya `.join()` ile sonucu alabilir.

## 🧨 2️⃣ softDeleteByIdAsync()

````java
@Override
public CompletableFuture<Void> softDeleteByIdAsync(ID id) {
    return CompletableFuture.runAsync(() -> {
        entityManager.getTransaction().begin();
        try {
            T entity = entityManager.find(entityClass, id);
            if (entity != null) {
                entity.markAsDeleted();
                entityManager.merge(entity);
            }
            entityManager.getTransaction().commit();
        } catch (Exception e) {
            entityManager.getTransaction().rollback();
            throw new RuntimeException(e);
        }
    }, executor);
}
````

#### 📘 Ne yapar:

* `runAsync` → Gerçekleştirilen işlem bir sonuç döndürmez (`Void`).

* ID’ye göre entity bulunur.

* `markAsDeleted()` çağrılarak `isActive = false` yapılır.

* Güncellenen entity kaydedilir (`merge`).

* Transaction commit edilir.

🧠 “Soft delete” nedir?

Veritabanındaki satırı `silmez`, sadece `pasif hale getirir.`
Böylece “geri alma” veya “kayıt geçmişi” mümkün olur.

## 💣 3️⃣ hardDeleteByIdAsync()

````java
@Override
public CompletableFuture<Void> hardDeleteByIdAsync(ID id) {
    return CompletableFuture.runAsync(() -> {
        entityManager.getTransaction().begin();
        try {
            T entity = entityManager.find(entityClass, id);
            if (entity != null) {
                entityManager.remove(entity);
            }
            entityManager.getTransaction().commit();
        } catch (Exception e) {
            entityManager.getTransaction().rollback();
            throw new RuntimeException(e);
        }
    }, executor);
}
````

#### 📘 Ne yapar:

* ID ile entity bulunur.

* `entityManager.remove(entity)` → veritabanından kalıcı olarak siler (`DELETE` SQL).

* Transaction commit edilir.


## 🔍 4️⃣ findByIdAsync()

````java
@Override
public CompletableFuture<T> findByIdAsync(ID id) {
    return CompletableFuture.supplyAsync(() -> {
        T entity = entityManager.find(entityClass, id);
        if (entity != null && entity.getIsActive()) {
            return entity;
        }
        return null;
    }, executor);
}
````

#### 📘 Ne yapar:

- `entityManager.find(...)` → ID’ye göre kayıt getirir.

- Eğer kayıt __aktif (isActive = true)__ değilse `null` döner.

- Asenkron çalıştığı için `supplyAsync` kullanılır.


## 📜 5️⃣ findAllAsync()

````java
@Override
public CompletableFuture<List<T>> findAllAsync() {
    return CompletableFuture.supplyAsync(() -> {
        String jpql = "SELECT e FROM " + entityClass.getSimpleName() + " e WHERE e.isActive = TRUE";
        return entityManager.createQuery(jpql, entityClass).getResultList();
    }, executor);
}
````

#### 📘 Ne yapar:

1. Tüm aktif (`isActive = TRUE`) kayıtları getirir.

2. JPQL (Java Persistence Query Language) kullanılır.

    - SQL değil, entity adlarına göre sorgular yazılır.

3. Asenkron çalışır, sonucu `List<T>` olarak döndürür.


## ⚙️ ExecutorService Neden Kullanılıyor?

`CompletableFuture` asenkron çalışır ama hangi thread’de çalışacağı belirtilmezse,
varsayılan olarak ForkJoinPool.commonPool() kullanır.

Bu kodda özel olarak:

````java
this.executor = Executors.newFixedThreadPool(4);
````

iyerek 4 thread’lik bir özel thread havuzu tanımlanmış.
Böylece repository’ye özel thread yönetimi yapılabilir.

💡 Öneri: Uygulama kapanırken `executor.shutdown()` çağırmak gerekir.
Aksi halde JVM açık kalabilir.


## 🧭 Özet Tablo

| Metot                   | Ne yapar                                     | Dönen Tip                    | Açıklama                 |
| ----------------------- | -------------------------------------------- | ---------------------------- | ------------------------ |
| `saveAsync()`           | Yeni kayıt ekler veya mevcut kaydı günceller | `CompletableFuture<T>`       | DB’ye veri yazar         |
| `softDeleteByIdAsync()` | Kaydı pasif hale getirir (`isActive=false`)  | `CompletableFuture<Void>`    | Silmez, işaretler        |
| `hardDeleteByIdAsync()` | Kaydı kalıcı olarak siler                    | `CompletableFuture<Void>`    | Gerçek `DELETE`          |
| `findByIdAsync()`       | ID’ye göre aktif kaydı bulur                 | `CompletableFuture<T>`       | Pasif olanları döndürmez |
| `findAllAsync()`        | Tüm aktif kayıtları getirir                  | `CompletableFuture<List<T>>` | JPQL sorgusu çalıştırır  |


## 🧠 Ek Bilgi: EntityManager Hakkında

`EntityManager` thread-safe değildir ⚠️
Yani aynı `EntityManager` nesnesi birden fazla thread tarafından aynı anda kullanılmamalı.

Bu kodda `ExecutorService` kullanıldığı için, eğer aynı `entityManager` nesnesi paylaşılırsa (örneğin birden fazla async çağrı yapılırsa), eşzamanlı erişim sorunu olabilir.

✅ En güvenli çözüm:
Her `CompletableFuture` içinde kendi `EntityManager`’ını `EntityManagerFactory`’den üretmek.
Ama senin yapın basitse (tek thread’de test veya demo amaçlı), bu haliyle de çalışır.

İstersen bir sonraki adımda bu kodu “thread-safe hale getirilmiş” versiyonuyla da gösterebilirim (EntityManagerFactory kullanarak).
İster misin o şekilde geliştireyim?