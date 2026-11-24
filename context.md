# context.md — TransitFlow Project Context

> **Read this file first, every session.** It is the single source of truth for how this project is built.
> Then read `CHECKPOINT.md` to see what is already done. The full specification is `TransitFlow_PRD.md` (v2.0).

---

## 1. What we are building

**TransitFlow** is a public bus transportation management web app and a **Java OOP academic project**.

- **Passenger portal:** search trips, see seat map, hold seats, pay (simulated), get ticket, cancel, give feedback.
- **Admin portal:** manage buses, routes/stops, drivers, schedules, trips, fares, bookings, complaints, reports.
- **Driver portal:** view own trips, update trip status.

Grading cares about: **clear OOP, design patterns, modern Java 21, correct business rules, tests.**

## 2. Tech stack (Java ecosystem only)

| Concern | Choice |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot (current stable from start.spring.io), Maven Wrapper |
| Web/UI | Spring MVC + Thymeleaf + Bootstrap 5 via WebJars. **No JavaScript required for any MVP feature.** |
| Security | Spring Security, session form login, CSRF on, BCrypt |
| Data | Spring Data JPA / Hibernate, MySQL 8, **Flyway** owns the schema |
| Validation | Jakarta Bean Validation |
| Tests | JUnit 5, AssertJ, Mockito, MockMvc, `@DataJpaTest`, H2 (MySQL mode), Testcontainers MySQL, JaCoCo |
| Extras | OpenPDF (PDF), ZXing (QR), Spring Mail, springdoc-openapi, PlantUML (diagrams) |
| **Not used** | Lombok, JWT, React/Angular/any JS framework, `ddl-auto=update` |

Root package: `com.transitflow`

## 3. Architecture rules

```
Browser → web/ or api/ Controller → service/ → repository/ → MySQL
```

1. **Controllers are thin:** validate the input DTO, call **one** service method, return a view or DTO. No business logic, no repository calls.
2. **Services own business rules and transactions** (`@Transactional` on service methods only).
3. **Entities protect their state:** change status only through intention methods (`booking.confirm()`, `trip.changeStatus(next)`, `tripSeat.hold(...)`), not public setters on status fields.
4. **DTOs are `record`s.** Never expose entities to Thymeleaf forms or JSON directly.
5. **Notifications go through Spring events** (`@TransactionalEventListener(phase = AFTER_COMMIT)`). Services never call email or notification code directly.
6. **Time goes through an injected `java.time.Clock`.** Never call `LocalDateTime.now()` without a clock. App zone is `Asia/Kolkata`.
7. **Money is `BigDecimal`**, scale 2, `RoundingMode.HALF_UP`. Never `double` or `float`.
8. **Enums are stored as strings** (`@Enumerated(EnumType.STRING)`).
9. **Schema changes happen only through new Flyway files** (`V{n}__description.sql`). Never edit an applied migration.
10. Config values live in `transitflow.*` properties bound to a `record AppProperties`.

## 4. Package layout

```
com.transitflow
├── config/        security, scheduling, AppProperties
├── domain/model/  JPA entities
├── domain/enums/  Role, BusCategory, BusStatus, DriverAvailability, TripStatus, SeatStatus,
│                  BookingStatus, PaymentStatus, PaymentMethod, RefundStatus, ComplaintCategory, ComplaintStatus
├── repository/
├── service/{auth,transport,booking,fare,payment,cancellation,notification,report,feedback,tracking}/
├── event/         domain events + listeners
├── scheduler/     @Scheduled jobs
├── web/           Thymeleaf controllers   (templates in resources/templates/{auth,passenger,admin,driver,fragments})
├── api/           REST controllers
├── dto/           records
├── exception/     hierarchy + GlobalExceptionHandler (pages) + ApiExceptionHandler (ProblemDetail)
└── util/
```

## 5. Domain glossary

| Term | Meaning |
|---|---|
| **Route** | Source → destination with ordered **BusStops** (each has `distanceFromSourceKm`, `minutesFromDeparture`). |
| **Schedule** | Recurring template: route + default bus + default driver + `LocalTime` departure + `EnumSet<DayOfWeek>` + validity dates. |
| **Trip** | A concrete journey on one date, generated from a schedule. Has its own bus, driver, `departureAt`, `arrivalAt`, and status. |
| **TripSeat** | One row per seat per trip. Status `AVAILABLE → HELD → BOOKED` (back to `AVAILABLE` on cancel or expiry). Has `@Version`. |
| **Booking** | A passenger's purchase on one trip. Status `PENDING_PAYMENT → CONFIRMED → CANCELLED`, or `PENDING_PAYMENT → EXPIRED`. Public ID = `reference` like `TF-7K3QX9`. |
| **BookingSeat** | Seat inside a booking (composition) with a **fare snapshot**. |
| **Hold** | Temporary reservation of seats for `holdMinutes` (default 10) while paying. |
| **FareRule** | Configurable rate per km, category multiplier, reservation fee, minimum fare. |
| **CancellationRule** | Refund % by hours-before-departure band. |

## 6. Critical business rules (must never break)

1. **No double booking:** `UNIQUE(trip_id, seat_number)` on `trip_seats` plus `@Version` optimistic locking. Lock failures become `SeatUnavailableException`.
2. **No overlapping trips** for the same bus or driver (non-cancelled trips, including the turnaround buffer, default 30 min). Overlap test: `a.start < b.end + buffer && a.end + buffer > b.start`.
3. Only `OPERATIONAL` buses and `AVAILABLE` drivers with a licence valid on the trip date can be assigned.
4. A booking becomes `CONFIRMED` **only** after a successful payment, inside one transaction that also marks seats `BOOKED` and creates the ticket.
5. Expired holds are released by `HoldExpiryJob` every minute.
6. Trip status changes must pass `TripStatus.canTransitionTo()`.
7. Fare example to verify: 145 km × ₹1.50 × 1.2 (AC) = ₹261.00 + ₹10.00 fee = **₹271.00/seat**.
8. Cancellation refunds: ≥24h → 90%, 2–24h → 50%, <2h → not allowed, operator-cancelled → 100%.
9. Passengers see only their own bookings; drivers see and update only their own trips.
10. Past trips cannot be booked; MVP bookings are full-route only.

## 7. Design patterns (each must be visible in the code)

| Pattern | Classes |
|---|---|
| Strategy | `FareStrategy`, `CancellationPolicy`, `PaymentGateway`, `NotificationChannel` |
| Decorator | `ReservationFeeDecorator`, `DiscountDecorator` |
| Observer | Spring events (`BookingConfirmedEvent`, …) + listeners |
| Factory | `FareStrategyFactory` |
| State | `TripStatus` / `BookingStatus` enums with transition rules |
| Template Method | `AbstractReportGenerator` |
| Builder | `TicketPdfBuilder` |

## 8. Java 21 features to use

Records for DTOs and projections · `sealed interface PaymentResult permits PaymentSuccess, PaymentFailure, PaymentPending` · pattern-matching `switch` with record patterns · enums with behaviour · `spring.threads.virtual.enabled=true` · `getFirst()`/`getLast()` on sequenced collections · text blocks for native SQL.

## 9. Coding conventions

- Constructor injection only (no `@Autowired` on fields); classes `final` where sensible.
- Explicit getters; setters only where a form or JPA needs them. **No Lombok.**
- Names: `XxxService`, `XxxRepository`, `XxxController` (web), `XxxApiController` (REST), `XxxForm` / `XxxView` / `XxxRequest` / `XxxResponse` records.
- Javadoc on every public service method and on every interface, stating which OOP concept or pattern it demonstrates (helps the viva).
- Log with SLF4J; never log passwords, tokens, or payment details.
- Thymeleaf: `th:text` only for user content (never `th:utext`); shared layout in `templates/fragments/`.
- Each new feature includes tests: unit tests for rules, MockMvc tests for access control.

## 10. Commands

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev   # run locally (MySQL)
./mvnw test                                             # unit + slice tests
./mvnw verify                                           # all tests + JaCoCo report (target/site/jacoco)
```

Profiles: `dev` (local MySQL + seed data), `test` (H2), `it` (Testcontainers MySQL).
Secrets: `DB_USERNAME`, `DB_PASSWORD`, `MAIL_USERNAME`, `MAIL_PASSWORD`, or a git-ignored `application-local.yml`.

## 11. Seed accounts (dev profile only)

| Role | Email | Password |
|---|---|---|
| SUPER_ADMIN | super@transitflow.dev | Admin@123 |
| TRANSPORT_ADMIN | admin@transitflow.dev | Admin@123 |
| DRIVER | driver1@transitflow.dev | Driver@123 |
| PASSENGER | passenger1@transitflow.dev | Pass@123 |

## 12. How to work in this repo (for humans and AI assistants)

1. Read `context.md` → `CHECKPOINT.md` → the relevant PRD section.
2. Work on **one phase at a time** from `PHASE_PROMPTS.md`.
3. Don't start the next phase until `./mvnw verify` is green.
4. At the end of each phase, **append a checkpoint entry** to `CHECKPOINT.md` and commit: `git commit -m "checkpoint: phase N complete"`, then `git tag phase-N`.
5. If a decision changes something in this file or the PRD, update the file and log the decision in `CHECKPOINT.md` → *Decision Log*.
