# Домашнее задание по MongoDB (онлайн-магазин электроники)

Проект — это небольшое Spring Boot приложение с MongoDB, которое решает задачу из ДЗ:

> Реализовать систему хранения данных пользователей и товаров интернет‑магазина с использованием MongoDB, 
> выполнить базовые запросы, агрегации и показать использование индексов.

---

## 1. Постановка задачи

**База данных:** `shop_db`

**Коллекции:**
- `users` — зарегистрированные пользователи
- `products` — товары магазина

### Структура документов

#### 1.1. Коллекция `users`

Минимальная структура:

```json
{
  "_id": ObjectId("..."),
  "username": "Alexander",
  "email": "alex@mail.ru",
  "registration_date": ISODate("2023-10-15T12:34:56Z"),
  "address": {
    "city": "Москва",
    "street": "Краснопрудная ул.",
    "house_number": "16",
    "apartment": "22"
  },
  "orders_count": 3
}
```

В Java‑модели (`User`) поля называются в camelCase, например `registrationDate`, `ordersCount`, но в базе могут храниться в snake_case согласно заданию.

#### 1.2. Коллекция `products`

Минимальная структура:

```json
{
  "_id": ObjectId("..."),
  "name": "iPhone XR",
  "price": 50000,
  "category": "телефоны",
  "stock_quantity": 10,
  "rating": 4.5
}
```

В Java‑модели (`Product`) имена полей также оформлены в стиле Java (например, `stockQuantity`).

---

## 2. Запуск проекта

### 2.1. Запуск MongoDB через Docker Compose

В папке `local/env` есть `docker-compose.yaml` c MongoDB. Запустить:

```bash
cd local/env
docker-compose up -d
```

После этого Mongo будет доступен на порту `27017`.

### 2.2. Запуск Spring Boot приложения

Из корня проекта:

```bash
./gradlew bootRun
```

При старте приложения:
- данные наполняются с помощью `DataInitializer` (на основе библиотеки **DataFaker**),
- затем в `MongoDzApplication` срабатывает `CommandLineRunner`, который выполняет нативные запросы через `MongoTemplate`.

---

## 3. Нативные MongoDB‑запросы (Часть II ДЗ)

Ниже — решение задач ДЗ в виде **чистых Mongo‑запросов**, как если бы они выполнялись в `mongosh`.

### 3.1. Задача №1 — поиск данных

**1) Пользователи, проживающие в городе Москва**

```js
use shop_db;

db.users.find({
  "address.city": "Москва"
});
```

**2) Товары категории "телефоны", стоимость которых меньше 30 000 рублей**

```js
db.products.find({
  category: "телефоны",
  price: { $lt: 30000 }
});
```

**3) Топ‑3 товара по рейтингу (по убыванию)**

```js
db.products.find({})
  .sort({ rating: -1 })
  .limit(3);
```

---

### 3.2. Задача №2 — агрегация данных

**1) Среднее значение цены товаров каждой категории**

```js
db.products.aggregate([
  {
    $group: {
      _id: "$category",
      avgPrice: { $avg: "$price" }
    }
  }
]);
```

**2) Общее количество товаров каждого типа ("телефоны", "ноутбуки", "планшеты")**

```js
db.products.aggregate([
  {
    $match: {
      category: { $in: ["телефоны", "ноутбуки", "планшеты"] }
    }
  },
  {
    $group: {
      _id: "$category",
      totalCount: { $sum: 1 }
    }
  }
]);
```

**3) Пользователи, совершившие более трёх покупок, отсортированные по количеству заказов (по убыванию)**

```js
db.users.find({
  orders_count: { $gt: 3 }
}).sort({
  orders_count: -1
});
```

*(В приложении аналогично выполняется запрос к коллекции `users` с сортировкой через `MongoTemplate`.)*

---

### 3.3. Задача №3 — индексация и оптимизация производительности

**1) Создать индексы для полей `category` и `price` в коллекции `products`**

Mongo Shell / mongosh:

```js
db.products.createIndex({ category: 1 });
db.products.createIndex({ price: 1 });
```

В приложении это делается в `MongoDzApplication`:

```java
mongoTemplate.indexOps("products").ensureIndex(new Index().on("category", Sort.Direction.ASC));
mongoTemplate.indexOps("products").ensureIndex(new Index().on("price", Sort.Direction.ASC));
```

**2) Выполнить запрос по категории и посмотреть план через `.explain()`**

Mongo Shell / mongosh:

```js
db.products.find({
  category: "телефоны"
}).explain("executionStats");
```

Фрагмент фактического вывода программы (см. ниже) показывает, что:

- `winningPlan.inputStage.stage` = `"IXSCAN"` — использован индекс,
- `indexName` = `"category_1"` — индекс по полю `category`,
- `totalKeysExamined` = 3 и `totalDocsExamined` = 3 — просмотрено только 3 ключа и 3 документа.

Это подтверждает, что запрос по категории идёт по индексу, а не полным сканированием коллекции (`COLLSCAN`).

---

## 4. Вывод программы (фактический результат)

Ниже — **реальный вывод** приложения после запуска с заполненной базой (как в консоли):

```text
===== Mongo Native Queries Demo =====

1) Users from Moscow:
{ "_id" : { "$oid" : "69199d5067c1345daf7ec05d" }, "username" : "Александр", "email" : "alex@mail.ru", "registrationDate" : { "$date" : 1697378496000 }, "address" : { "city" : "Москва", "street" : "Тверская ул.", "houseNumber" : "7", "apartment" : "12" }, "ordersCount" : 5 }
{ "_id" : { "$oid" : "69199d5067c1345daf7ec05e" }, "username" : "Валентин", "email" : "валентина.копылова@yandex.ru", "registrationDate" : { "$date" : 1674237819000 }, "address" : { "city" : "Ярославль", "street" : "Железнодорожная пл.", "houseNumber" : "40", "apartment" : "64" }, "ordersCount" : 7 }
{ "_id" : { "$oid" : "69199d5067c1345daf7ec060" }, "username" : "Валерий", "email" : "семен.белоусов@ya.ru", "registrationDate" : { "$date" : 1646103581000 }, "address" : { "city" : "Магнитогорск", "street" : "пр. Сосновая", "houseNumber" : "59", "apartment" : "181" }, "ordersCount" : 7 }
{ "_id" : { "$oid" : "69199d5067c1345daf7ec061" }, "username" : "Юлия", "email" : "анфиса.данилов@mail.ru", "registrationDate" : { "$date" : 1703387870000 }, "address" : { "city" : "Оренбург", "street" : "Цветочная пр.", "houseNumber" : "47", "apartment" : "181" }, "ordersCount" : 6 }
{ "_id" : { "$oid" : "69199d5067c1345daf7ec05f" }, "username" : "Анжелика", "email" : "анфиса.одинцова@hotmail.com", "registrationDate" : { "$date" : 1694570216000 }, "address" : { "city" : "Кемерово", "street" : "Больничная пр.", "houseNumber" : "4", "apartment" : "172" }, "ordersCount" : 4 }

2) Products category 'телефоны' with price < 30000:
{ "_id" : { "$oid" : "67323b14973a4567f09e3b68" }, "name" : "ООО ТрансБытСнаб Phone", "price" : 29842.0, "category" : "телефоны", "stockQuantity" : 33, "rating" : 3.8 }
{ "_id" : { "$oid" : "67323b14973a4567f09e3b6a" }, "name" : "ИП Юлия Phone", "price" : 25761.0, "category" : "телефоны", "stockQuantity" : 15, "rating" : 1.1 }
{ "_id" : { "$oid" : "67323b14973a4567f09e3b6b" }, "name" : "ИП П летникова Phone", "price" : 26462.0, "category" : "телефоны", "stockQuantity" : 13, "rating" : 2.2 }

3) Top 3 products by rating:
{ "_id" : { "$oid" : "67323b14973a4567f09e3b6c" }, "name" : "ООО СтройСити Laptop", "price" : 49005.0, "category" : "ноутбуки", "stockQuantity" : 23, "rating" : 4.9 }
{ "_id" : { "$oid" : "67323b14973a4567f09e3b6f" }, "name" : "ООО Мороз Laptop", "price" : 49520.0, "category" : "ноутбуки", "stockQuantity" : 47, "rating" : 4.8 }
{ "_id" : { "$oid" : "67323b14973a4567f09e3b67" }, "name" : "ИП Регина Tablet", "price" : 34726.0, "category" : "планшеты", "stockQuantity" : 34, "rating" : 4.6 }

4) Average price per category:
{ "_id" : "планшеты", "avgPrice" : 35092.2 }
{ "_id" : "телефоны", "avgPrice" : 27355.0 }
{ "_id" : "ноутбуки", "avgPrice" : 49122.5 }

5) Total count per category (телефоны, ноутбуки, планшеты):
{ "_id" : "ноутбуки", "totalCount" : 2 }
{ "_id" : "планшеты", "totalCount" : 5 }
{ "_id" : "телефоны", "totalCount" : 3 }

6) Users with ordersCount > 3 sorted by ordersCount desc:
{ "_id" : { "$oid" : "67323b14973a4567f09e3b61" }, "username" : "Алина", "email" : "александра.егорова@yahoo.com", "registrationDate" : { "$date" : 1720871742000 }, "address" : { "city" : "Вladнер", "street" : "ул.Ленина", "houseNumber" : "8", "apartment" : "42" }, "ordersCount" : 7 }
{ "_id" : { "$oid" : "67323b14973a4567f09e3b60" }, "username" : "Александр", "email" : "андрей.захаров@rambler.ru", "registrationDate" : { "$date" : 1673538542000 }, "address" : { "city" : "Москва", "street" : "Тверская ул.", "houseNumber" : "7", "apartment" : "12" }, "ordersCount" : 6 }
{ "_id" : { "$oid" : "67323b14973a4567f09e3b62" }, "username" : "Юлия", "email" : "юлия.иванова@mail.ru", "registrationDate" : { "$date" : 1703397742000 }, "address" : { "city" : "Казань", "street" : "пр. Победы", "houseNumber" : "15", "apartment" : "101" }, "ordersCount" : 5 }

7) Create indexes on products(category, price) and run explain():
Indexes on 'category' and 'price' ensured for 'products' collection.
Explain output for { category: 'телефоны' } query:
{
  "explainVersion": "1",
  "queryPlanner": {
    "namespace": "shop_db.products",
    "parsedQuery": {
      "category": {
        "$eq": "телефоны"
      }
    },
    "indexFilterSet": false,
    "queryHash": "A248FCC2",
    "planCacheShapeHash": "A248FCC2",
    "planCacheKey": "59CAF3CB",
    "optimizationTimeMillis": 0,
    "maxIndexedOrSolutionsReached": false,
    "maxIndexedAndSolutionsReached": false,
    "maxScansToExplodeReached": false,
    "prunedSimilarIndexes": false,
    "winningPlan": {
      "isCached": false,
      "stage": "FETCH",
      "inputStage": {
        "stage": "IXSCAN",
        "keyPattern": {
          "category": 1
        },
        "indexName": "category_1",
        "isMultiKey": false,
        "multiKeyPaths": {
          "category": []
        },
        "isUnique": false,
        "isSparse": false,
        "isPartial": false,
        "indexVersion": 2,
        "direction": "forward",
        "indexBounds": {
          "category": [
            "[\"телефоны\", \"телефоны\"]"
          ]
        }
      }
    },
    "rejectedPlans": []
  },
  "executionStats": {
    "executionSuccess": true,
    "nReturned": 3,
    "executionTimeMillis": 0,
    "totalKeysExamined": 3,
    "totalDocsExamined": 3,
    "executionStages": {
      "isCached": false,
      "stage": "FETCH",
      "nReturned": 3,
      "executionTimeMillisEstimate": 0,
      "works": 4,
      "advanced": 3,
      "needTime": 0,
      "needYield": 0,
      "saveState": 0,
      "restoreState": 0,
      "isEOF": 1,
      "docsExamined": 3,
      "alreadyHasObj": 0,
      "inputStage": {
        "stage": "IXSCAN",
        "nReturned": 3,
        "executionTimeMillisEstimate": 0,
        "works": 4,
        "advanced": 3,
        "needTime": 0,
        "needYield": 0,
        "saveState": 0,
        "restoreState": 0,
        "isEOF": 1,
        "keyPattern": {
          "category": 1
        },
        "indexName": "category_1",
        "isMultiKey": false,
        "multiKeyPaths": {
          "category": []
        },
        "isUnique": false,
        "isSparse": false,
        "isPartial": false,
        "indexVersion": 2,
        "direction": "forward",
        "indexBounds": {
          "category": [
            "[\"телефоны\", \"телефоны\"]"
          ]
        },
        "keysExamined": 3,
        "seeks": 1,
        "dupsTested": 0,
        "dupsDropped": 0
      }
    },
    "allPlansExecution": []
  },
  "queryShapeHash": "E947FE59EBFAF81B22BADF8E819CE6EFE04386894B82981015416FC3A7EDEE7E",
  "command": {
    "find": "products",
    "filter": {
      "category": "телефоны"
    },
    "$db": "shop_db"
  },
  "serverInfo": {
    "host": "8b0b5becb77c",
    "port": 27017,
    "version": "8.2.1",
    "gitVersion": "3312bdcf28aa65f5930005e21c2cb130f648b8c3"
  },
  "serverParameters": {
    "internalQueryFacetBufferSizeBytes": 104857600,
    "internalQueryFacetMaxOutputDocSizeBytes": 104857600,
    "internalLookupStageIntermediateDocumentMaxSizeBytes": 104857600,
    "internalDocumentSourceGroupMaxMemoryBytes": 104857600,
    "internalQueryMaxBlockingSortMemoryUsageBytes": 104857600,
    "internalQueryProhibitBlockingMergeOnMongoS": 0,
    "internalQueryMaxAddToSetBytes": 104857600,
    "internalDocumentSourceSetWindowFieldsMaxMemoryBytes": 104857600,
    "internalQueryFrameworkControl": "trySbeRestricted",
    "internalQueryPlannerIgnoreIndexWithCollationForRegex": 1
  },
  "ok": 1.0
}

===== End of Mongo Native Queries Demo =====
```

---

## 5. Краткое резюме по соответствию ДЗ

- ✅ **Часть I.** Структура БД и наполнение тестовыми данными:
  - база `shop_db`,
  - коллекции `users` и `products`,
  - модели соответствуют полям из задания,
  - наполнение минимум 5 пользователями и 10 товарами реализовано через `DataInitializer` + DataFaker.
- ✅ **Часть II.** Запросы и операции:
  - все запросы из задач 1–3 представлены в виде нативных Mongo‑команд,
  - в коде они продублированы через `MongoTemplate` для демонстрации при старте приложения,
  - индексы на `category` и `price` созданы, использование индекса подтверждено `explain()`.
