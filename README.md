# Хотелски резервации

Проект по Java със Spring Boot за хотелски резервации. Има хотели, стаи, екстри, сезони и гости, а през API-то се правят резервации, сменят се статуси и се търсят свободни стаи.

Основното нещо, което проектът прави различно от обикновено CRUD, е двойната резервация. Ако двама души резервират една стая за застъпващи се дати по едно и също време, минава само единият, а другият получава 409. Цената се смята според сезона и има отстъпка за дълъг престой.

## Технологии

- Java 25 и Spring Boot 4.1.1
- PostgreSQL 18
- Spring Data JPA, MapStruct, Lombok, Jakarta Validation
- springdoc за Swagger UI
- JUnit, Mockito и H2 за тестовете

## Как работи

| Entity        | Полета                                                                   | Връзки                                                  |
| ------------- | ------------------------------------------------------------------------ | ------------------------------------------------------- |
| `Hotel`       | id, name, city, address, description                                     | една към много с `Room`                                 |
| `Room`        | id, roomNumber, type, capacity, pricePerNight                            | много към едно с `Hotel`, много към много с `RoomExtra` |
| `RoomExtra`   | id, name                                                                 | много към много с `Room`                                |
| `Season`      | id, name, startDate, endDate, priceMultiplier                            | без връзки                                              |
| `Guest`       | id, firstName, lastName, email, phoneNumber                              | една към много с `Reservation`                          |
| `Reservation` | id, checkInDate, checkOutDate, guestCount, totalPrice, status, createdAt | много към едно с `Guest` и `Room`                       |

`RoomExtra` са екстрите на стаята - WiFi, телевизор, климатик, закуска. Връзката е Many-to-Many и се пази в join table `room_extras`.

`Season` е период с различна цена. Например `Winter 2026` с `priceMultiplier = 1.3` прави нощувките 30% по-скъпи.

Резервациите имат четири статуса - `CONFIRMED`, `CHECKED_IN`, `CHECKED_OUT` и `CANCELLED`:

- Нова резервация започва като `CONFIRMED`.
- `CONFIRMED` може да стане `CHECKED_IN` на или след датата за настаняване.
- `CHECKED_IN` може да стане `CHECKED_OUT` след датата за настаняване.
- Отказ е възможен само от `CONFIRMED` и само преди настаняване.
- Ако преходът не е позволен, API-то връща 409.

### Свободни стаи и двойна резервация

За свободните стаи има custom `@Query`, който връща стаите с достатъчен капацитет и без резервация за застъпващи се дати. Две резервации се застъпват, когато `existing.checkInDate < new.checkOutDate` и `existing.checkOutDate > new.checkInDate`. Отказаните резервации не блокират стаята.

При създаване на резервация стаята се заключва в transaction преди проверката за застъпване. Затова, ако две заявки дойдат едновременно, втората изчаква първата и накрая получава 409, вместо да се запише два пъти.

### Цени

- Всяка нощувка се проверява дали влиза в сезон. Ако влиза, цената е `pricePerNight * priceMultiplier`, иначе е базовата.
- За 7 или повече нощувки има 10% отстъпка върху общата сума.
- `totalPrice` се пази в резервацията и не се преизчислява, ако сезоните се променят после.
- Сезоните не могат да се застъпват. При застъпване API-то връща 409.

## Endpoint-и

| Method           | Path                               | Описание                                              |
| ---------------- | ---------------------------------- | ----------------------------------------------------- |
| GET, POST        | `/api/hotels`                      | Списък и създаване на хотели                          |
| GET, PUT, DELETE | `/api/hotels/{id}`                 | Четене, редакция и изтриване на хотел                 |
| GET, POST        | `/api/rooms`                       | Всички стаи (може и по `hotelId`) и създаване на стая |
| GET, PUT, DELETE | `/api/rooms/{id}`                  | Четене, редакция и изтриване на стая                  |
| GET              | `/api/rooms/available`             | Свободни стаи по хотел, дати и брой гости             |
| GET, POST        | `/api/extras`                      | Списък и създаване на екстри                          |
| GET, PUT, DELETE | `/api/extras/{id}`                 | Четене, редакция и изтриване на екстра                |
| GET, POST        | `/api/seasons`                     | Списък и създаване на сезони                          |
| GET, PUT, DELETE | `/api/seasons/{id}`                | Четене, редакция и изтриване на сезон                 |
| GET, POST        | `/api/guests`                      | Списък и създаване на гости                           |
| GET, PUT, DELETE | `/api/guests/{id}`                 | Четене, редакция и изтриване на гост                  |
| POST             | `/api/reservations`                | Създаване на резервация                               |
| GET              | `/api/reservations`                | Всички резервации (може и по `guestId`)               |
| GET              | `/api/reservations/{id}`           | Една резервация по id                                 |
| PATCH            | `/api/reservations/{id}/cancel`    | Отказване на резервация                               |
| PATCH            | `/api/reservations/{id}/check-in`  | Настаняване                                           |
| PATCH            | `/api/reservations/{id}/check-out` | Освобождаване на стаята                               |

`POST` връща 201, `GET`/`PUT`/`PATCH` - 200, `DELETE` - 204. Липсващ запис е 404, невалидни данни - 400, конфликт - 409. Грешките от валидацията и бизнес логиката излизат като `ProblemDetail` от `GlobalExceptionHandler`.

Ако хотелът има стаи, стаята има резервации, гостът има резервации или екстра се използва от стая, изтриването връща 409.

## Как да стартираш

Трябват ти Java 25 и PostgreSQL 18.

```sql
CREATE ROLE java_project LOGIN PASSWORD 'твоята_парола';
CREATE DATABASE java_project OWNER java_project;
```

Копирай `.env.example` като `.env`:

```
Copy-Item .env.example .env
```

Отвори `.env` и сложи твоите данни:

```
DB_URL=jdbc:postgresql://localhost:5432/java_project
DB_USERNAME=java_project
DB_PASSWORD=твоята_парола
```

`.env` не се качва в GitHub.

След това от папката на проекта:

```
.\mvnw spring-boot:run
```

Схемата се създава автоматично. Ако базата е празна, при стартиране се добавят примерни данни - 2 хотела, 5 стаи, 4 екстри, 2 сезона и 2 гости. Swagger UI е на [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html).

## Демо

Всичко по-долу се прави през Swagger UI с "Try it out".

1. `GET /api/hotels` връща двата хотела - Sea Garden Hotel и Rila Hotel.
2. `GET /api/rooms?hotelId=1` връща стаите на първия хотел - 101, 102 и 201.
3. `GET /api/rooms/available?hotelId=1&checkInDate=2026-12-10&checkOutDate=2026-12-12&guestCount=2` връща 102 и 201. Стая 101 е с капацитет 1, затова не влиза.
4. Създай резервация:

    ```json
    {
        "roomId": 2,
        "guestId": 1,
        "checkInDate": "2026-12-10",
        "checkOutDate": "2026-12-12",
        "guestCount": 2
    }
    ```

    Отговорът е 201 с `totalPrice: 312.00`. Стая 102 е 120 на нощ, зимата е с множител 1.3 и две нощувки излизат `120 * 1.3 * 2`.

5. Пусни същата заявка пак. Връща 409, а `GET /api/rooms/available` вече не показва стая 102.
6. `PATCH /api/reservations/{id}/cancel` (id-то е от отговора) връща 200 и стаята пак е свободна. След това същата резервация минава отново.
7. `PATCH /api/reservations/{id}/check-in` преди датата за настаняване връща 409. След датата минава.

Датите трябва да са днес или в бъдеще, а check-out да е след check-in. Ако примерните дати вече са минали, сложи други - цената зависи от сезона.

## Тестове

```
.\mvnw test
```

31 теста.

- `PricingServiceTest` - сезонна цена, отстъпка за 7+ нощувки, закръгляне.
- `ReservationServiceTest` - правилата за дати, капацитет, застъпване и статуси.
- `ReservationIntegrationTest` - цяла резервация: създаване, 409 при застъпване, отказ и нова резервация.
- `ReservationConcurrencyTest` - две едновременни резервации на една стая; едната минава, другата получава 409.
- `BusinessRulesIntegrationTest` - изтриване на хотел, стая, гост или екстра със зависимости и застъпващи се сезони.

## Покритие на изискванията

| Изискване                                    | Как е покрито                                                                               |
| -------------------------------------------- | ------------------------------------------------------------------------------------------- |
| Минимум 5 смислени таблици                   | 6 entity-та - `Hotel`, `Room`, `RoomExtra`, `Season`, `Guest`, `Reservation`                |
| Поне една Many-to-Many и една Many-to-One    | `Room` ↔ `RoomExtra` през `room_extras`; `Room` → `Hotel`, `Reservation` → `Guest` и `Room` |
| Controller, Service, Repository, DTO, Mapper | едноименни пакети в `com.tu.javaproject`                                                    |
| Поне една custom заявка с `@Query`           | `RoomRepository.findAvailable` и `ReservationRepository.countOverlapping`                   |
| Validation и глобални грешки                 | анотации в DTO-тата; `GlobalExceptionHandler` връща `ProblemDetail` за 400, 404 и 409       |
| Swagger/OpenAPI                              | springdoc, `OpenApiConfig` и описание на всеки endpoint                                     |
| Автоматизирани тестове + integration тест    | 31 теста; `ReservationIntegrationTest` покрива целия бизнес сценарий                        |
| Не само CRUD                                 | сезонни цени, статуси на резервация и pessimistic lock срещу двойна резервация              |

## Кой какво прави

- Виктор - entity-та, repository-та, seed данни, резервации и статуси, защита от двойна резервация, глобални грешки, Swagger.
- Недежда - DTO-та, mapper-и, CRUD за хотели, стаи, екстри, сезони и гости, валидации, сезонни цени.
