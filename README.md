# Винная коллекция

Домашнее задание по базам данных · вариант 22 · Обухова (Пологова) Анастасия

Проект хранит сведения о винодельнях, физических бутылках, сертификатах подлинности, коллекционерах и покупках. Стек проекта — Java 17, Spring Boot 3.5, Spring Data JPA, Hibernate и PostgreSQL 17.

## Модель данных

| Сущность | Таблица | Основные поля |
| --- | --- | --- |
| Коллекционер | `collector` | `id`, ФИО, уникальный email |
| Винодельня | `winery` | `id`, название, страна |
| Бутылка | `bottle` | `id`, `winery_id`, название вина, год урожая, объём в мл |
| Сертификат подлинности | `authenticity_certificate` | `bottle_id`, уникальный номер сертификата, дата выдачи |
| Покупка | `purchase` | `id`, `collector_id`, `winery_id`, `bottle_id`, дата покупки, цена в рублях |

```mermaid
erDiagram
    WINERY ||--o{ BOTTLE : "выпускает"
    BOTTLE ||--|| AUTHENTICITY_CERTIFICATE : "имеет"
    WINERY ||--o{ PURCHASE : "продаёт"
    COLLECTOR ||--o{ PURCHASE : "совершает"
    BOTTLE ||--o| PURCHASE : "продаётся"

    WINERY {
        bigint id PK
        varchar name
        varchar country
    }
    BOTTLE {
        bigint id PK,FK "обратная ссылка на сертификат"
        bigint winery_id FK
        varchar wine_name
        int vintage
        int volume_ml
    }
    AUTHENTICITY_CERTIFICATE {
        bigint bottle_id PK,FK
        varchar certificate_number UK
        date issued_on
    }
    COLLECTOR {
        bigint id PK
        varchar full_name
        varchar email UK
    }
    PURCHASE {
        bigint id PK
        bigint collector_id FK
        bigint winery_id FK
        bigint bottle_id FK,UK
        date purchased_on
        numeric price
    }
```

- **1:N, винодельня — бутылка.** У каждой бутылки одна винодельня. Её ключ хранится в `bottle.winery_id`. В Java связь отображается через `@ManyToOne` и `@OneToMany`.
- **N:M, винодельня — коллекционер.** У каждой покупки есть винодельня, коллекционер, дата и цена. Один коллекционер может покупать у разных виноделен, а одна винодельня может продавать разным коллекционерам. В классе `Purchase` это две связи `@ManyToOne`.
- **1:1, бутылка — сертификат.** `authenticity_certificate.bottle_id` одновременно первичный и внешний ключ. В JPA общий ключ отображён через `@OneToOne` и `@MapsId`. Обратный внешний ключ проверяется при завершении транзакции, поэтому PostgreSQL требует сертификат у каждой бутылки и позволяет записать обе строки одной операцией.

В этой модели покупка относится к одной физической бутылке, а для каждого экземпляра фиксируется одна продажа. Две бутылки одного вина могут иметь одинаковый год и разные сертификаты. Составной внешний ключ `purchase (bottle_id, winery_id)` проверяет, что в покупке указана винодельня именно этой бутылки.

## Запуск

Понадобятся JDK 17 или новее, Maven и Docker Compose. Из корня проекта выполните:

```bash
docker compose up -d --wait
mvn spring-boot:run
```

Сервер доступен на [http://localhost:8080/api/wineries](http://localhost:8080/api/wineries), PostgreSQL слушает `localhost:5433`. При первом запуске Spring создаёт схему из `schema.sql`, Hibernate проверяет её соответствие сущностям, а `data.sql` добавляет 3 винодельни, 3 коллекционеров, 5 бутылок с сертификатами и 3 покупки. Повторный запуск сохраняет данные и пропускает уже добавленные примеры.

Для подключения к существующей базе задайте переменные `DB_URL`, `DB_USERNAME` и `DB_PASSWORD`. Примеры можно отключить через `SPRING_SQL_INIT_DATA_LOCATIONS=optional:classpath:no-demo-data.sql`.

## HTTP API

| Метод и адрес | Что делает |
| --- | --- |
| `GET /api/wineries`, `POST /api/wineries` | Список и добавление виноделен |
| `GET /api/collectors`, `POST /api/collectors` | Список и регистрация коллекционеров |
| `GET /api/bottles` | Поиск бутылок по любому сочетанию параметров `wineryId`, `vintage`, `country` |
| `POST /api/bottles` | Добавление бутылки вместе с сертификатом |
| `GET /api/bottles/{id}` | Бутылка с винодельней и сертификатом |
| `GET /api/bottles/{id}/certificate` | Сертификат выбранной бутылки |
| `GET /api/certificates?number=DEMO-001` | Поиск сертификата по точному номеру |
| `GET /api/purchases?from=2024-03-10&to=2024-04-02` | Покупки за период, обе даты включены |
| `POST /api/purchases` | Регистрация покупки с датой и ценой |
| `GET /api/collectors/{id}/purchases/summary` | Количество покупок и общая сумма |

Готовые запросы с JSON лежат в [http/requests.http](http/requests.http). Откройте файл в IntelliJ IDEA и запускайте запросы отдельно. На начальных данных отчёт коллекционера с ID `1` возвращает две покупки на сумму 11 600 рублей. При повторной покупке той же бутылки сервер возвращает `409`, при обращении к отсутствующей записи — `404`, при отрицательной цене — `400`.

## Проверка работы приложения

1. Запросите бутылки винодельни с ID `1` и сертификат одной из них. Затем создайте новую бутылку с сертификатом через один POST-запрос.
2. Запросите покупки за период. В данных Анна купила бутылки у двух виноделен, а у «Каменного склона» покупали и Анна, и Илья. Так видны обе стороны связи N:M.
3. Выполните поиск с параметрами `wineryId=1&vintage=2019`. `CriteriaBuilder` добавляет условия только для переданных параметров. Запрос покупок за период использует JPQL с `JOIN FETCH`, а для отчёта о расходах применяется нативный SQL с `COUNT` и `SUM`.
4. Зарегистрируйте покупку созданной бутылки и повторите запрос. Уникальное ограничение на `purchase.bottle_id` защищает от повторной продажи, в том числе при одновременных запросах.

## Самопроверка

| Пункт задания | Класс или метод | Проверка |
| --- | --- | --- |
| Пять сущностей и связи 1:N, N:M, 1:1 | `Winery.bottles`, `Bottle.winery`, `Purchase.collector`, `Purchase.winery`, `Bottle.certificate` | Список бутылок винодельни, покупки за период, сертификат бутылки |
| По одному `JpaRepository` на сущность | Пять интерфейсов в пакете `repository` | Сверить с пятью классами в пакете `domain` |
| Запрос из имени метода | `AuthenticityCertificateRepository.findByCertificateNumber` | `GET /api/certificates?number=DEMO-001` |
| Нативный SQL | `PurchaseRepository.summarize` | `GET /api/collectors/1/purchases/summary` |
| JPQL | `PurchaseRepository.findInPeriod` | `GET /api/purchases?from=2024-03-10&to=2024-04-02` |
| Транзакция и прямой Criteria API в сервисе | `CollectionService.searchBottles` | Сравнить `GET /api/bottles` и `GET /api/bottles?wineryId=1&vintage=2019` |
