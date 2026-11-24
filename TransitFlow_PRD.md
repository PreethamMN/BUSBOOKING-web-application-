# Product Requirements Document (PRD)
## TransitFlow — Public Transportation Management System

**Project type:** Java OOP academic project
**Application type:** Responsive web application (server-rendered)
**Primary language:** Java 21 (LTS)
**Document version:** 2.0
**Document status:** Revised specification — ready for implementation

---

## 0. Revision History

| Version | Date | Summary |
|---|---|---|
| 1.0 | — | Initial proposed specification. |
| 2.0 | 2026-11-24 | Java-only revision: fixed double-booking schema flaw (new `trip_seats` table), added seat holds, missing tables, trip-level overlap checks, Java 21 features, design patterns, Java-ecosystem replacements for JS/external tools, measurable NFRs, concrete concurrency strategy, aligned MVP scope. See `CHECKPOINT.md` → Checkpoint 0 for the full change list. |

---

## 1. Project Overview

TransitFlow is a centralized public transportation management application designed to simplify bus operations and improve the passenger travel experience.

The system provides **three** experiences:

- **Passenger portal:** Search buses and routes, view schedules and seat availability, book and cancel tickets, make (simulated) payments, and manage journeys.
- **Administration portal:** Manage buses, drivers, routes, schedules, fares, bookings, users, complaints, and operational reports.
- **Driver portal:** View assigned trips, buses, and routes, and update trip status.

The application is built **entirely in the Java ecosystem**: Java 21, Spring Boot, server-side rendering with Thymeleaf, and a relational database. JavaScript is not required for any MVP feature; every page must work with plain HTML forms.

## 2. Problem Statement

Passengers can have difficulty finding suitable routes, checking schedules, understanding fares, and booking tickets. Transport operators may rely on fragmented or manual processes to manage buses, drivers, routes, schedules, and passenger records.

These issues lead to inconvenience, inefficient resource allocation, duplicate bookings, and poor visibility into transport operations.

TransitFlow digitizes these activities, makes booking and scheduling reliable, and makes travel information easier to access.

## 3. Goals and Objectives

1. Digitize bus and route management.
2. Let passengers search for buses by source, destination, and journey date.
3. Provide clear schedules, fares, and seat availability.
4. Support ticket booking, cancellation, and booking history.
5. Automate fare calculation using configurable rules.
6. Improve bus and driver allocation with conflict detection.
7. Maintain centralized passenger, trip, payment, and refund records.
8. Demonstrate core Java OOP concepts, design patterns, and modern Java 21 features through a practical application.
9. Provide an architecture that can support future enhancements.

## 4. Scope

### 4.1 In scope

- Role-based authentication and user management.
- Passenger, driver, bus, route, and stop management.
- Recurring schedules and automatic trip generation.
- Bus search and per-trip seat availability.
- Seat holds, ticket booking, and cancellation.
- Configurable fare calculation and simulated payment records.
- Cancellation policies and refund records.
- Admin dashboard and reports.
- Feedback and complaint management.
- Optional simulated bus tracking (Java-based simulator).

### 4.2 Out of scope for the initial release

- Live GPS data from real buses.
- Production-grade banking or payment processing.
- Integration with government transport systems unless an approved API is available.
- AI-based traffic prediction and route optimization.
- Hardware installation or onboard ticketing devices.
- **Segment (partial-route) booking.** In the MVP, a booking covers the full route from source to destination. Intermediate stops are displayed for information. Segment booking is a Version 3 enhancement (see §19).

## 5. User Roles and Permissions

Roles are modelled as a Java `enum Role { SUPER_ADMIN, TRANSPORT_ADMIN, DRIVER, PASSENGER }`.

| Role | Responsibilities |
|---|---|
| `SUPER_ADMIN` | Everything a Transport Admin can do, plus user/admin management, fare-rule and cancellation-policy configuration, audit-log access, and system settings. |
| `TRANSPORT_ADMIN` | Manage buses, drivers, routes, schedules, trips, bookings, and complaints; view reports. |
| `DRIVER` | View **own** assigned trips, buses, and routes; update status of own trips within allowed transitions. |
| `PASSENGER` | Search buses, view schedules, book/cancel eligible tickets, make payments, and submit feedback and complaints. |

Role-based access control is enforced with Spring Security at both URL level and method level (`@PreAuthorize`). Ownership checks (a passenger sees only their bookings; a driver sees only their trips) are enforced in the service layer.

## 6. Functional Requirements

### 6.1 Authentication and User Management

- Passenger self-registration and login.
- Drivers and admins are created by an admin (no self-registration).
- Password hashing with BCrypt.
- Forgot-password flow using a single-use, time-limited reset token (`password_reset_tokens`). In the MVP the reset link is logged to the console; from Version 2 it is emailed.
- Profile viewing and editing; password change.
- Account activation and deactivation (deactivated users cannot log in).
- Role-based dashboard redirection after login.
- Input validation with Jakarta Bean Validation and clear authentication error messages.
- Session-based authentication (Spring Security form login). No JWT in the MVP.

### 6.2 Passenger Management

- Create and maintain passenger profiles.
- Generate a unique, human-readable passenger code (e.g., `PSG-000123`).
- Store contact details.
- View upcoming and completed journeys.
- View booking and cancellation history.
- Download booking receipts and tickets (PDF from Version 2).

### 6.3 Bus Management

- Add, view, update, and deactivate buses.
- Unique registration numbers.
- Record category, capacity, seat layout (`seatsPerRow`), and amenities.
- Categories as a Java `enum BusCategory`: `ORDINARY`, `EXPRESS`, `AC`, `NON_AC`, `ELECTRIC`, `SLEEPER`.
- Operational status as `enum BusStatus`: `OPERATIONAL`, `UNDER_MAINTENANCE`, `INACTIVE`.
- Maintenance history (`bus_maintenance`): start date, end date, description, cost.
- A bus that is not `OPERATIONAL` cannot be assigned to new trips.

### 6.4 Route and Bus Stop Management

- Create, update, view, and deactivate routes.
- Define source and destination.
- Add intermediate stops in a defined order, each with `distance_from_source_km` and `minutes_from_departure`.
- Store total route distance and estimated duration.
- Search routes by source and destination.
- Validation: stop order is contiguous (1..n), distances strictly increase, the last stop's distance equals the route distance, source ≠ destination.

### 6.5 Schedule and Trip Management

- A **schedule** is a recurring template: route, default bus, default driver, departure time (`LocalTime`), days of week (`EnumSet<DayOfWeek>`), valid-from and valid-to dates.
- A **trip** is a concrete journey on one date, generated from a schedule. Each trip stores its own `bus_id`, `driver_id`, `departure_at`, and `arrival_at` (`LocalDateTime`, so overnight trips are supported), allowing per-day overrides.
- A scheduled Java job (`@Scheduled`, daily) generates trips for the next *N* days (configurable, default 30). Generation is idempotent (`UNIQUE(schedule_id, trip_date)`).
- When a trip is generated, its `trip_seats` rows are created from the bus's capacity and layout.
- View schedules and trips by date, route, bus, or driver.
- Modify or cancel individual trips or whole schedules. Cancelling a trip with confirmed bookings automatically cancels those bookings with a 100% refund and notifies passengers.
- Trip status as `enum TripStatus` with enforced transitions:

| From | Allowed to |
|---|---|
| `SCHEDULED` | `BOARDING`, `DELAYED`, `CANCELLED` |
| `DELAYED` | `BOARDING`, `DEPARTED`, `CANCELLED` |
| `BOARDING` | `DEPARTED`, `DELAYED` |
| `DEPARTED` | `COMPLETED` |
| `COMPLETED`, `CANCELLED` | — (terminal) |

- **Overlap prevention happens at trip level:** a bus or driver cannot have two non-cancelled trips where `existing.departure_at < new.arrival_at + buffer` and `existing.arrival_at + buffer > new.departure_at`. The turnaround buffer is configurable (default 30 minutes).
- Changing a trip's bus after bookings exist is allowed only if the new bus has the same or larger capacity.

### 6.6 Driver Management

- Admins register, view, update, and deactivate drivers. A driver is a `User` subtype with a login.
- Store contact details, licence number (unique), and licence expiry date.
- Driver availability as `enum DriverAvailability`: `AVAILABLE`, `ON_LEAVE`, `INACTIVE`.
- Assign drivers to schedules and trips.
- Prevent assignment when the driver is not `AVAILABLE`, when the licence expires before the trip date, or when there is an overlapping trip.
- The admin dashboard lists licences expiring within 30 days.

### 6.7 Passenger Bus Search

Passengers can:

- Search by source, destination, and journey date (past dates rejected).
- View matching trips with departure time, arrival time, duration, fare, bus category, and available seat count.
- Filter by bus category and departure-time window (morning, afternoon, evening, night).
- Sort by departure time, fare, or duration.
- View trip details including intermediate stops.

Search is implemented as a server-side form submission (GET with query parameters) so results are bookmarkable and require no JavaScript.

### 6.8 Seat Management and Ticket Booking

- Seat availability is stored per trip in `trip_seats`, with status as `enum SeatStatus`: `AVAILABLE`, `HELD`, `BOOKED`.
- Display a seat grid built from `seatsPerRow` and capacity (seat numbers such as `1A`, `1B`). It is rendered by Thymeleaf as a form of checkboxes, with held and booked seats disabled.
- Allow selection of 1–6 seats per booking (maximum configurable).
- On "Proceed to pay", the system creates a `Booking` with status `PENDING_PAYMENT` and marks the seats `HELD` with `held_until = now + holdMinutes` (default 10).
- A scheduled job releases expired holds and marks their bookings `EXPIRED`.
- Booking status as `enum BookingStatus`: `PENDING_PAYMENT`, `CONFIRMED`, `CANCELLED`, `EXPIRED`.
- Two users can never hold or book the same seat on the same trip (see §12).
- Show the full fare breakdown before payment.
- Generate a unique, non-sequential booking reference (e.g., `TF-7K3QX9`, using `SecureRandom` and an unambiguous base-32 alphabet).
- Confirm the booking only after payment succeeds. On confirmation, seats become `BOOKED` and a `Ticket` is generated.
- Passengers view tickets in the browser (MVP) and download them as PDF with a QR code (Version 2).

### 6.9 Fare Calculation and Payments

**Fare engine (Strategy + Decorator patterns):**

- `FareStrategy` interface with `DistanceFareStrategy` (default) and `FlatFareStrategy` (for short city routes).
- Decorators add components: `ReservationFeeDecorator` and `DiscountDecorator`.
- The result is a `FareBreakdown` record: base fare, category multiplier, fees, discount, total per seat, and total for the booking.
- All monetary values use `BigDecimal` with scale 2 and `RoundingMode.HALF_UP`. `double` and `float` are never used for money.
- Fare rules are stored in `fare_rules` (rate per km, category multiplier, reservation fee, minimum fare, active flag, effective-from date) and editable only by `SUPER_ADMIN`.
- Each `booking_seats` row stores a **snapshot** of the fare charged, so later rule changes don't alter past bookings.

**Illustrative fare calculation**

Assumptions: distance 145 km, rate ₹1.50/km, AC multiplier 1.2, reservation fee ₹10.00, no discount.

```
Base       = 145 × 1.50          = ₹217.50
Category   = 217.50 × 1.2        = ₹261.00
Fee        = + ₹10.00
Total/seat = ₹271.00
```

**Payments:**

- `PaymentGateway` interface. `SimulatedPaymentGateway` is used in the MVP. `RazorpaySandboxGateway` is optional in Version 2 and selected with `@ConditionalOnProperty`.
- The simulated gateway lets the user pick *Succeed* or *Fail*, so both paths can be demonstrated.
- Payment outcomes are a sealed hierarchy: `sealed interface PaymentResult permits PaymentSuccess, PaymentFailure, PaymentPending`, handled with an exhaustive pattern-matching `switch`.
- Record amount, method (`enum PaymentMethod`: `CARD`, `UPI`, `NET_BANKING`, `WALLET`, `SIMULATED`), timestamp, status (`enum PaymentStatus`: `PENDING`, `SUCCESS`, `FAILED`, `REFUNDED`), and a unique gateway reference.
- Each payment request carries a unique idempotency key, so a double-submitted form cannot charge twice.
- Generate payment receipts.
- Never store card numbers, CVVs, UPI PINs, or banking credentials.

### 6.10 Cancellation and Refund Management

- `CancellationPolicy` interface (Strategy). The MVP uses `TimeBasedCancellationPolicy`, driven by the `cancellation_rules` table. Default rules:

| Time before departure | Refund |
|---|---|
| ≥ 24 hours | 90% |
| 2 – 24 hours | 50% |
| < 2 hours | 0% (cancellation not allowed) |
| Trip cancelled by operator | 100% |

- Calculate refund and charge; show them to the passenger before confirmation.
- On a valid cancellation: booking → `CANCELLED`, seats → `AVAILABLE`, a `cancellations` record is created (reason, timestamp, actor, refund amount, charge), and a `refunds` record is created with status `PENDING`. The simulated processor marks it `PROCESSED`.
- Each booking can be cancelled at most once (`UNIQUE(booking_id)` on `cancellations`).

### 6.11 Bus Tracking (Version 3, simulated)

- A Java `TrackingSimulator` (`@Scheduled`) advances each `DEPARTED` trip along its ordered stops based on elapsed time, writing `bus_locations` rows (trip, latitude, longitude, last stop passed, recorded-at).
- Passenger view: a server-rendered **stop-by-stop progress list** (passed / current / upcoming), with last-updated time and estimated arrival per stop. No map library is required.
- Delayed trips are flagged when actual progress lags the schedule by more than a configurable threshold.
- `POST /api/tracking/location` accepts updates from an authorized driver (role `DRIVER`, own trip only) for future real-device use.
- An optional map (Leaflet.js + OpenStreetMap) is the only non-Java component and is explicitly optional.

### 6.12 Notifications and Alerts

Implemented with the **Observer** pattern through Spring application events (`BookingConfirmedEvent`, `BookingCancelledEvent`, `TripStatusChangedEvent`, `DriverAssignedEvent`, and others), handled by `@EventListener` classes. `BookingService` never calls notification code directly.

- Booking confirmation; payment success or failure; cancellation and refund updates.
- Departure reminders (scheduled job, configurable lead time).
- Schedule changes, trip cancellations, and delay alerts.
- Driver assignment notifications.
- Admin announcements.

Channels (each a `NotificationChannel` implementation):

- `InAppNotificationChannel` — MVP (stored in `notifications`; unread count in the header).
- `EmailNotificationChannel` — Version 2, using Spring Boot Mail with Thymeleaf email templates.
- SMS — optional future extension.

### 6.13 Admin Dashboard and Analytics

Metrics:

- Total passengers; total and operational buses; active drivers.
- Total routes; trips scheduled today.
- Bookings and cancellations (today / this month).
- Daily and monthly revenue (net of refunds).
- Seat occupancy % = booked seats ÷ total seats on completed and departed trips.
- Top 5 most-booked routes.
- Bus utilization = scheduled hours ÷ available hours.
- Driver licences expiring within 30 days.

Reports, filterable by date range, viewable as HTML tables and exportable as CSV (written with Java, no extra library):

- Daily and monthly bookings; revenue; passenger activity; bus utilization; driver and trip assignments; route performance; cancellations and refunds.

Aggregations use JPQL/SQL `GROUP BY` queries projected into Java `record`s, plus Java Streams (`Collectors.groupingBy`) where post-processing is needed.

### 6.14 Feedback and Complaint Management

- Passengers rate **completed** journeys they booked (1–5 stars plus comment; one rating per booking).
- Passengers submit complaints with a category (`enum ComplaintCategory`: `DELAY`, `STAFF_BEHAVIOUR`, `CLEANLINESS`, `BOOKING_ISSUE`, `REFUND_ISSUE`, `OTHER`).
- Complaint status (`enum ComplaintStatus`): `OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`.
- Admins respond; all responses are kept as complaint history.
- Feedback summary: average rating per route and per bus.

## 7. Non-Functional Requirements

| Requirement | Measurable target |
|---|---|
| Performance | Bus search returns in < 1 s and booking confirmation completes in < 2 s with 1,000 trips and 50,000 trip seats on a developer laptop. |
| Security | BCrypt passwords; CSRF enabled; every endpoint role-protected; ownership checks in services; no secrets in source. |
| Reliability | Zero double-bookings under the concurrency test (§17); booking and payment state always consistent. |
| Scalability | Layered, modular services; stateless service layer; DB indexes on all search and foreign-key columns. |
| Usability | Every MVP page usable without JavaScript and on a 360 px-wide mobile screen (Bootstrap 5 grid). |
| Maintainability | Layered packages; no business logic in controllers; ≥ 70% line coverage on the service layer (JaCoCo). |
| Compatibility | Latest two versions of Chrome, Firefox, Edge, and Safari. |
| Data integrity | Foreign keys, unique constraints, check constraints, and `@Transactional` boundaries; schema versioned with Flyway. |
| Availability | Global exception handling with friendly error pages; operational failures logged with SLF4J/Logback. |

## 8. Technology Stack (Java ecosystem)

### 8.1 Application stack

| Layer | Technology | Purpose |
|---|---|---|
| Language | Java 21 LTS | Application language and OOP implementation. |
| Framework | Spring Boot (current stable release from start.spring.io) | Configuration, dependency injection, scheduling. |
| Web | Spring MVC | Controllers for pages and REST. |
| Security | Spring Security | Session login, roles, CSRF, method security. |
| Views | Thymeleaf + `thymeleaf-extras-springsecurity6` | Server-side rendered pages. |
| Styling | HTML5, CSS3, Bootstrap 5 (WebJars) | Responsive layout, no build step. |
| Validation | Jakarta Bean Validation (Hibernate Validator) | Form and DTO validation (replaces JS validation). |
| Database | MySQL 8 | Persistent storage. |
| Test database | H2 (MySQL mode) and Testcontainers MySQL | Fast tests and realistic integration tests. |
| Data access | Spring Data JPA, Hibernate | ORM and repositories. |
| Migrations | Flyway | Versioned schema and seed scripts. |
| Build | Maven (with Maven Wrapper) | Builds and dependencies. |
| Boilerplate | *Not* Lombok — use records and explicit getters | Keeps OOP concepts visible for assessment. |
| PDF | OpenPDF | Ticket and receipt PDFs. |
| QR codes | ZXing | QR code on tickets. |
| Email | Spring Boot Mail (Jakarta Mail) | Email notifications. |
| API docs | springdoc-openapi | Swagger UI for REST endpoints. |
| Diagrams | PlantUML (Java) | UML class, use-case, and ER diagrams as code. |
| Logging | SLF4J + Logback | Application and audit logging. |
| Testing | JUnit 5, Mockito, AssertJ, Spring Boot Test, MockMvc | Unit, slice, and integration tests. |
| Coverage | JaCoCo | Coverage report. |
| Payment testing | Simulated gateway (MVP); Razorpay test mode (optional, V2) | Payment workflow. |
| Maps (optional, V3) | Leaflet.js + OpenStreetMap | Optional map view — the only non-Java component. |
| Version control | Git and GitHub | Source control. |
| IDE | IntelliJ IDEA, Eclipse, or VS Code | Development. |

### 8.2 Architecture

Layered architecture:

1. **Presentation:** Thymeleaf templates, Bootstrap, static assets.
2. **Controller:** `web` controllers return views; `api` controllers return JSON. Controllers validate input, call one service method, and map the result to a view or DTO.
3. **Service:** All business rules (fare, booking, scheduling, cancellation, validation). Transaction boundaries live here.
4. **Repository:** Spring Data JPA interfaces and custom queries.
5. **Database:** MySQL, schema owned by Flyway.

Request flow: `Browser → Controller → Service → Repository → MySQL`

Cross-cutting concerns: `@ControllerAdvice` for page errors, `@RestControllerAdvice` returning `ProblemDetail` for the API, application events for notifications, `@Scheduled` jobs for trip generation, hold expiry, reminders, and tracking simulation.

## 9. Java OOP and Design

### 9.1 OOP concepts

| Concept | Application in TransitFlow |
|---|---|
| Classes and objects | `Bus`, `Route`, `BusStop`, `Schedule`, `Trip`, `TripSeat`, `Booking`, `Ticket`, `Payment`, … |
| Encapsulation | Private fields; state changes only through intention-revealing methods (`booking.confirm()`, `trip.changeStatus(next)`, `tripSeat.hold(until)`), not public setters for status. |
| Inheritance | `abstract class User` → `Passenger`, `Driver`, `Admin` (JPA `@Inheritance(strategy = JOINED)`). |
| Abstraction | `abstract class User`; `FareStrategy`, `PaymentGateway`, `CancellationPolicy`, `NotificationChannel` interfaces. |
| Polymorphism | Multiple `FareStrategy`, `PaymentGateway`, `CancellationPolicy`, and `NotificationChannel` implementations used through their interface types. |
| Interfaces | The four contracts above, each with ≥ 2 real implementations. |
| Association | Trip ↔ Driver, Trip ↔ Bus, Schedule ↔ Route. |
| Aggregation | Route aggregates ordered `BusStop`s. |
| Composition | `Booking` owns its `BookingSeat`s (`cascade = ALL, orphanRemoval = true`). |
| Exception handling | Custom hierarchy rooted at `TransitFlowException` (§9.5). |
| Collections & generics | `EnumSet<DayOfWeek>`, `Map<BusCategory, BigDecimal>`, Streams for reports, generic `PageResult<T>` record. |

### 9.2 Design patterns

| Pattern | Where |
|---|---|
| Strategy | `FareStrategy`, `CancellationPolicy`, `PaymentGateway` |
| Decorator | Fare components (`ReservationFeeDecorator`, `DiscountDecorator`) |
| Observer | Spring application events → notification listeners |
| Factory | `FareStrategyFactory` chooses a strategy by route type |
| State (enum-based) | `TripStatus.canTransitionTo()`, `BookingStatus` transitions |
| Repository | Spring Data JPA |
| Template Method | `AbstractReportGenerator` (query → transform → render HTML/CSV) |
| Builder | `TicketPdfBuilder` |

### 9.3 Java 21 features

| Feature | Usage |
|---|---|
| Records | All DTOs and query projections (`BusSearchRequest`, `TripSearchResult`, `FareBreakdown`, `SeatView`, `RevenueRow`) |
| Sealed interfaces | `PaymentResult`; `FareComponent` |
| Pattern matching for `switch` | Handling payment results, report types, status rendering |
| Record patterns | Deconstructing `PaymentSuccess(var ref, var amount)` in switches |
| Enums with behaviour | `TripStatus`, `BookingStatus`, `BusCategory` (display name) |
| Virtual threads | `spring.threads.virtual.enabled=true` |
| Sequenced collections | `route.getStops().getFirst()` / `.getLast()` |
| `java.time` | `LocalDate`, `LocalTime`, `LocalDateTime`, `Duration`, `DayOfWeek`; app zone `Asia/Kolkata` |
| Text blocks | Native SQL in custom repository queries; email templates in tests |

### 9.4 Example: inheritance, encapsulation, state rules

```java
@Entity
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String fullName;
    @Column(unique = true, nullable = false)
    private String email;
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    private Role role;
    private boolean active = true;

    public abstract String dashboardPath();

    public void deactivate() { this.active = false; }
    // getters; no setter for passwordHash outside UserService
}

@Entity
public class Passenger extends User {
    private String passengerCode;
    private String phone;

    @Override
    public String dashboardPath() { return "/passenger/dashboard"; }
}

public enum TripStatus {
    SCHEDULED, BOARDING, DEPARTED, DELAYED, COMPLETED, CANCELLED;

    public boolean canTransitionTo(TripStatus next) {
        return switch (this) {
            case SCHEDULED -> EnumSet.of(BOARDING, DELAYED, CANCELLED).contains(next);
            case DELAYED   -> EnumSet.of(BOARDING, DEPARTED, CANCELLED).contains(next);
            case BOARDING  -> EnumSet.of(DEPARTED, DELAYED).contains(next);
            case DEPARTED  -> next == COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
    }
}
```

### 9.5 Exception hierarchy

```
TransitFlowException (abstract, RuntimeException)
├── ResourceNotFoundException
├── ValidationException
│   ├── InvalidRouteException
│   └── PastJourneyDateException
├── ConflictException
│   ├── SeatUnavailableException
│   ├── BusScheduleConflictException
│   └── DriverScheduleConflictException
├── BusinessRuleException
│   ├── DriverUnavailableException
│   ├── BusNotOperationalException
│   ├── CancellationNotAllowedException
│   ├── InvalidTripStatusTransitionException
│   └── HoldExpiredException
├── PaymentException
└── AccessDeniedToResourceException
```

Each maps to an HTTP status and a user-friendly message in the global handlers.

### 9.6 Package structure

```text
com.transitflow/
├── TransitFlowApplication.java
├── config/            SecurityConfig, SchedulingConfig, AppProperties (@ConfigurationProperties record), WebConfig
├── domain/
│   ├── model/         User, Passenger, Driver, Admin, Bus, BusMaintenance, Route, BusStop, Schedule, Trip,
│   │                  TripSeat, Booking, BookingSeat, Ticket, Payment, Refund, Cancellation, FareRule,
│   │                  CancellationRule, Feedback, Complaint, ComplaintResponse, Notification,
│   │                  AuditLog, PasswordResetToken, BusLocation
│   └── enums/         Role, BusCategory, BusStatus, DriverAvailability, TripStatus, SeatStatus,
│                      BookingStatus, PaymentStatus, PaymentMethod, RefundStatus, ComplaintCategory, ComplaintStatus
├── repository/
├── service/
│   ├── auth/          UserService, PasswordResetService, CurrentUserService
│   ├── transport/     BusService, RouteService, DriverService, ScheduleService, TripService, TripGenerationService
│   ├── booking/       SearchService, SeatService, BookingService, TicketService, ReferenceGenerator
│   ├── fare/          FareService, FareStrategy, DistanceFareStrategy, FlatFareStrategy, decorators, FareStrategyFactory
│   ├── payment/       PaymentService, PaymentGateway, SimulatedPaymentGateway, PaymentResult (sealed)
│   ├── cancellation/  CancellationService, CancellationPolicy, TimeBasedCancellationPolicy, RefundService
│   ├── notification/  NotificationService, NotificationChannel, InAppNotificationChannel, EmailNotificationChannel
│   ├── report/        DashboardService, AbstractReportGenerator, concrete report generators
│   ├── feedback/      FeedbackService, ComplaintService
│   └── tracking/      TrackingService, TrackingSimulator
├── event/             Domain events and listeners
├── scheduler/         TripGenerationJob, HoldExpiryJob, DepartureReminderJob
├── web/               Thymeleaf controllers (auth, passenger, admin, driver)
├── api/               REST controllers
├── dto/               Records for forms, views, and API
├── exception/         Exception hierarchy, GlobalExceptionHandler, ApiExceptionHandler
└── util/              Money, DateTimeUtil, CsvWriter
```

## 10. Database Design

All tables use `BIGINT` auto-increment primary keys, `created_at`/`updated_at` timestamps, `VARCHAR` enums stored as strings (`@Enumerated(EnumType.STRING)`), and `DECIMAL(10,2)` for money. The schema is created by Flyway migrations (`V1__…sql`), never by `ddl-auto`.

| Table | Key columns | Constraints / indexes |
|---|---|---|
| `users` | id, full_name, email, password_hash, role, active | UNIQUE(email) |
| `passengers` | user_id (PK, FK users), passenger_code, phone | UNIQUE(passenger_code) |
| `drivers` | user_id (PK, FK users), phone, licence_number, licence_expiry, availability | UNIQUE(licence_number) |
| `admins` | user_id (PK, FK users) | — |
| `password_reset_tokens` | id, user_id, token_hash, expires_at, used_at | UNIQUE(token_hash) |
| `buses` | id, registration_number, category, capacity, seats_per_row, amenities, status | UNIQUE(registration_number); CHECK(capacity > 0) |
| `bus_maintenance` | id, bus_id, start_date, end_date, description, cost | FK bus |
| `routes` | id, code, source, destination, distance_km, est_duration_minutes, active | UNIQUE(code); INDEX(source, destination) |
| `bus_stops` | id, route_id, stop_name, stop_order, distance_from_source_km, minutes_from_departure, latitude, longitude | UNIQUE(route_id, stop_order) |
| `schedules` | id, route_id, default_bus_id, default_driver_id, departure_time, days_of_week, valid_from, valid_to, active | FKs |
| `trips` | id, schedule_id, route_id, bus_id, driver_id, trip_date, departure_at, arrival_at, status | UNIQUE(schedule_id, trip_date); INDEX(route_id, trip_date); INDEX(bus_id, departure_at); INDEX(driver_id, departure_at) |
| `trip_seats` | id, trip_id, seat_number, status, held_until, booking_id, version | **UNIQUE(trip_id, seat_number)**; INDEX(trip_id, status) |
| `bookings` | id, reference, passenger_id, trip_id, status, total_amount, hold_expires_at | UNIQUE(reference); INDEX(passenger_id); INDEX(status, hold_expires_at) |
| `booking_seats` | id, booking_id, trip_seat_id, seat_number, fare | FK booking, FK trip_seat |
| `tickets` | id, booking_id, ticket_number, issued_at | UNIQUE(booking_id); UNIQUE(ticket_number) |
| `payments` | id, booking_id, amount, method, status, gateway_reference, idempotency_key, paid_at | UNIQUE(gateway_reference); UNIQUE(idempotency_key) |
| `cancellations` | id, booking_id, reason, cancelled_by_user_id, cancelled_at, refund_amount, charge_amount | UNIQUE(booking_id) |
| `refunds` | id, payment_id, booking_id, amount, status, processed_at | FK payment |
| `fare_rules` | id, category, rate_per_km, category_multiplier, reservation_fee, min_fare, effective_from, active | INDEX(category, active) |
| `cancellation_rules` | id, min_hours_before, max_hours_before, refund_percent, active | — |
| `feedback` | id, booking_id, passenger_id, trip_id, rating, comments | UNIQUE(booking_id); CHECK(rating BETWEEN 1 AND 5) |
| `complaints` | id, passenger_id, trip_id (nullable), category, subject, description, status | INDEX(status) |
| `complaint_responses` | id, complaint_id, responder_id, message | FK complaint |
| `notifications` | id, user_id, type, message, read_at | INDEX(user_id, read_at) |
| `audit_logs` | id, actor_user_id, action, entity_type, entity_id, details, created_at | INDEX(entity_type, entity_id) |
| `bus_locations` | id, trip_id, latitude, longitude, last_stop_order, recorded_at | INDEX(trip_id, recorded_at) |

**Why `trip_seats` replaces v1's `seats` table:** v1's `booking_seats` had no `trip_id`, so the required "same seat cannot be booked twice for the same trip" constraint could not be expressed. A cancelled booking would also have blocked the seat permanently. `trip_seats` gives exactly one row per seat per trip. Its status changes `AVAILABLE → HELD → BOOKED`, and back to `AVAILABLE` on cancellation or expiry. The unique constraint and the optimistic-lock `version` column together guarantee correctness.

### 10.1 Key relationships

- A user is exactly one of Passenger, Driver, or Admin (JOINED inheritance).
- A passenger has many bookings; a booking has many booking seats (composition), at most one ticket, many payments (retries), and at most one cancellation.
- A route has many ordered bus stops.
- A schedule generates one trip per matching date; a trip has one bus, one driver, and *capacity* trip seats.
- A bus has many trips and many maintenance records; a driver has many non-overlapping trips.

## 11. Concurrency and Booking Consistency

1. **Seat hold** (`SeatService.holdSeats`, `@Transactional`): load the requested `TripSeat` rows, verify each is `AVAILABLE` (or `HELD` with an expired `held_until`), then call `tripSeat.hold(bookingId, until)`. `TripSeat` has `@Version`, so if another transaction changed any of those rows first, Hibernate throws `ObjectOptimisticLockingFailureException`. The service translates it into `SeatUnavailableException` ("One or more selected seats were just taken").
2. **Database backstop:** `UNIQUE(trip_id, seat_number)` guarantees there is only one seat row; any `DataIntegrityViolationException` is also translated.
3. **Confirmation** (`BookingService.confirmPayment`, `@Transactional`): verify the booking is still `PENDING_PAYMENT` and the hold hasn't expired, record the payment, mark seats `BOOKED`, set the booking to `CONFIRMED`, create the ticket, and publish `BookingConfirmedEvent` (listeners run `@TransactionalEventListener(phase = AFTER_COMMIT)`).
4. **Expiry** (`HoldExpiryJob`, every minute): bookings that are `PENDING_PAYMENT` with `hold_expires_at < now` → `EXPIRED`; their seats → `AVAILABLE`.
5. **Idempotency:** the payment form carries a hidden idempotency key; a repeated submit returns the existing result.

## 12. REST API

The primary UI is server-rendered; the REST API supports testing, Swagger documentation, and future clients. It uses the same session authentication and CSRF protection (CSRF disabled only for `/api/**` when tested with HTTP Basic in the `dev` profile).

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| POST | `/api/auth/register` | public | Register passenger |
| GET | `/api/buses` | admin | List buses |
| POST | `/api/buses` | admin | Add bus |
| PUT | `/api/buses/{id}` | admin | Update bus |
| GET | `/api/routes` | any | List routes |
| POST | `/api/routes` | admin | Create route with stops |
| GET | `/api/trips/search?source=&destination=&date=&category=&sort=` | any | Search trips |
| GET | `/api/trips/{id}/seats` | any | Seat availability |
| POST | `/api/bookings` | passenger | Hold seats and create pending booking |
| POST | `/api/bookings/{ref}/payments` | passenger (owner) | Pay for booking |
| GET | `/api/bookings/{ref}` | passenger (owner), admin | View booking |
| GET | `/api/bookings/{ref}/cancellation-quote` | passenger (owner) | Preview refund |
| POST | `/api/bookings/{ref}/cancel` | passenger (owner), admin | Cancel booking |
| GET | `/api/bookings/me` | passenger | Booking history |
| GET | `/api/driver/trips` | driver | Own assigned trips |
| PATCH | `/api/driver/trips/{id}/status` | driver (assigned) | Update trip status |
| POST | `/api/tracking/location` | driver (assigned) | Submit location (V3) |
| GET | `/api/tracking/trips/{tripId}` | any | Latest progress (V3) |

Errors are returned as RFC 9457 `ProblemDetail` JSON. Bookings are identified by their public reference, never by database ID.

## 13. Key User Workflows

### 13.1 Passenger booking

1. Passenger registers or logs in.
2. Enters source, destination, and journey date.
3. Sees matching trips with fares and available seats; filters and sorts.
4. Opens a trip and sees the seat grid.
5. Selects seats and clicks *Proceed*; the seats are held for 10 minutes and a pending booking is created.
6. Reviews the fare breakdown and countdown to hold expiry.
7. Completes the simulated payment.
8. On success: booking confirmed, ticket generated, in-app notification. On failure: booking stays pending until the hold expires; the passenger may retry.
9. Views or downloads the ticket.

### 13.2 Admin

1. Logs in → admin dashboard.
2. Adds buses; creates routes with stops; registers drivers.
3. Creates schedules; the system generates trips.
4. Adjusts individual trips (bus or driver swap, cancellation) with conflict checks.
5. Monitors bookings; handles complaints.
6. Reviews dashboard metrics and exports reports.

### 13.3 Driver

1. Logs in → driver dashboard showing today's and upcoming trips.
2. Views route stops and bus details.
3. Updates trip status within allowed transitions.
4. Marks trip `COMPLETED`.

## 14. Business Rules and Validation

1. Each bus has a unique registration number.
2. Each user has a unique email address.
3. A bus cannot have overlapping non-cancelled trips (including turnaround buffer).
4. A driver cannot have overlapping non-cancelled trips (including turnaround buffer).
5. A seat can be held or booked by only one booking per trip at any time.
6. A booking must reference a valid passenger and a `SCHEDULED` or `DELAYED` trip.
7. A booking is confirmed only after a successful payment.
8. Cancelled and expired bookings release their seats.
9. Refunds follow the active cancellation rules; operator-cancelled trips refund 100%.
10. Only admins modify master bus, route, schedule, and trip data; only `SUPER_ADMIN` modifies fare and cancellation rules.
11. A driver can view and update only their assigned trips.
12. Trips whose departure time has passed cannot be booked.
13. The fare charged is stored per seat at booking time and never recalculated afterwards.
14. Seat holds expire after a configurable period (default 10 minutes).
15. A non-operational bus or unavailable driver cannot be assigned.
16. A driver whose licence expires before the trip date cannot be assigned.
17. Trip status changes must follow the allowed-transition table (§6.5).
18. Feedback is allowed only for `COMPLETED` trips on the passenger's own `CONFIRMED` bookings, once per booking.
19. Maximum seats per booking is configurable (default 6).
20. A bus swap on a trip with bookings requires equal or greater capacity.

## 15. Security Requirements

- Spring Security form login with session fixation protection; logout invalidates the session.
- BCrypt password hashing (strength 10+); minimum password length 8.
- URL rules by role plus `@PreAuthorize` on service methods; ownership checks in services.
- CSRF protection on all forms (Thymeleaf adds tokens automatically).
- Validate input with Bean Validation; Thymeleaf escapes output by default (`th:text`, never `th:utext` for user content).
- JPA parameter binding only; no string-concatenated queries.
- Login lockout after 5 failed attempts for 15 minutes (tracked in the service layer).
- Password-reset tokens: random, stored hashed, single-use, expire in 30 minutes.
- Secrets (DB password, mail credentials, gateway keys) come from environment variables or a git-ignored `application-local.yml`.
- Audit log for admin actions (create/update/deactivate on master data, rule changes, trip cancellations, user role changes).
- HTTPS in production.
- Never store card numbers, CVVs, UPI PINs, or banking passwords.

## 16. Configuration (application properties)

```yaml
transitflow:
  zone: Asia/Kolkata
  booking:
    hold-minutes: 10
    max-seats-per-booking: 6
  trips:
    generate-days-ahead: 30
    turnaround-buffer-minutes: 30
  reminders:
    departure-lead-hours: 3
  tracking:
    simulator-enabled: false
    delay-threshold-minutes: 10
  payment:
    gateway: simulated   # simulated | razorpay
```

Bound to a Java `record AppProperties(...)` with `@ConfigurationProperties` and validated with `@Validated`.

## 17. Testing Requirements

| Test type | Example | Tooling |
|---|---|---|
| Unit | Fare strategies and decorators, cancellation policy, `TripStatus` transitions, reference generator, overlap detection | JUnit 5, AssertJ, Mockito |
| Repository slice | Custom search and report queries | `@DataJpaTest` + H2 / Testcontainers |
| Web slice | Controllers, validation errors, role access (403s) | `@WebMvcTest`, MockMvc, `@WithMockUser` |
| Integration | Full booking flow: search → hold → pay → ticket → cancel → refund | `@SpringBootTest` + Testcontainers MySQL |
| Exception | Invalid route, past date, unavailable seat, expired hold, illegal status change | JUnit 5 |
| **Concurrency** | 10 threads try to hold the same seat at once; exactly 1 succeeds, 9 get `SeatUnavailableException` | `ExecutorService`, `CountDownLatch` |
| Scheduler | Trip generation is idempotent; expired holds are released | JUnit 5 with a fixed `Clock` bean |
| Security | Passenger can't access admin URLs or other passengers' bookings; driver can't update another driver's trip | MockMvc |
| Regression | Full suite runs on every commit | `mvn verify` (GitHub Actions optional) |

Time-dependent code must use an injected `java.time.Clock` so tests can freeze time.

## 18. Development Roadmap

The detailed, copy-paste build prompts for each phase are in `PHASE_PROMPTS.md`. Progress is recorded in `CHECKPOINT.md`.

| Phase | Name | Release |
|---|---|---|
| 0 | Project setup and foundations | MVP |
| 1 | Domain core and authentication | MVP |
| 2 | Bus, route, and stop management | MVP |
| 3 | Drivers, schedules, trips, and driver portal | MVP |
| 4 | Fare engine, search, and seat map | MVP |
| 5 | Booking, seat holds, and simulated payment | MVP |
| 6 | Cancellation, refunds, history, and basic dashboard | MVP → tag `v1.0` |
| 7 | PDF tickets, notifications, email, feedback, and complaints | V2 |
| 8 | Reports, analytics, audit log, optional Razorpay | V2 → tag `v2.0` |
| 9 | Simulated tracking, ETA, and delay alerts | V3 |
| 10 | Hardening, documentation, diagrams, and submission | Final → tag `v3.0` |

## 19. Release Priorities

### Version 1 — MVP

- Passenger, admin, and driver authentication with role redirection.
- Bus, route/stop, driver, schedule, and trip management with conflict checks.
- Trip generation from recurring schedules.
- Bus search with filters and sorting.
- Per-trip seat availability, selection, and holds.
- Configurable fare calculation with breakdown.
- **Simulated payment** confirming bookings.
- Ticket view (HTML).
- Booking history and cancellation with refund records.
- MySQL persistence via Flyway.
- Basic admin dashboard; driver portal with status updates.
- Concurrency test proving no double-booking.

### Version 2 — Enhanced

- PDF tickets and receipts with QR code (OpenPDF + ZXing).
- In-app and email notifications through events; emailed password reset.
- Feedback and complaints.
- Full reports with CSV export; audit log viewer.
- Optional Razorpay test-mode gateway.

### Version 3 — Advanced

- Simulated tracking with stop-progress view and ETA.
- Delay detection and alerts.
- Optional Leaflet map.
- Segment (partial-route) booking.
- Demand and utilization analytics.

## 20. Future Enhancements

- AI-assisted route and schedule optimization.
- Traffic-aware ETAs.
- QR ticket scanning by drivers (validation endpoint).
- Digital travel passes and subscriptions.
- Multilingual interface (Spring `MessageSource`, English/Hindi).
- Electric-bus charging management.
- Passenger demand forecasting.
- Integration with authorized public transport data APIs.

These are possibilities, not guaranteed features.

## 21. Expected Deliverables

- Complete Java source code (Maven project, builds with `./mvnw verify`).
- Flyway migration scripts and seed data.
- Passenger portal, admin portal, driver portal.
- Swagger UI API documentation (springdoc-openapi).
- UML class diagram, use-case diagram, sequence diagram (booking), and ERD — written in **PlantUML** and rendered to PNG.
- Test suite with JaCoCo coverage report.
- `README.md` (setup and run), `context.md`, `CHECKPOINT.md`.
- Project report and presentation.

## 22. Acceptance Criteria

The MVP is complete when:

- Users log in and land on the dashboard for their role; forbidden pages return 403.
- Admins can create and manage buses, routes with stops, drivers, and schedules; trips are generated automatically.
- Assigning an overlapping, non-operational, or unavailable bus or driver is rejected with a clear message.
- Passengers can search by source, destination, and date, and filter and sort the results.
- Seat availability is correct per trip; held and booked seats cannot be selected.
- The concurrency test passes: exactly one of 10 simultaneous holds on a seat succeeds.
- Fares match the configured rules and the worked example in §6.9 (₹271.00 per seat).
- A successful simulated payment confirms the booking and issues a ticket; a failed payment does not.
- Unpaid holds expire and release seats automatically.
- A valid cancellation applies the correct refund percentage, releases seats, and creates cancellation and refund records.
- Drivers can only see and update their own trips, following the allowed status transitions.
- All records persist in MySQL through Flyway-managed schema.
- Every OOP concept in §9.1 and pattern in §9.2 can be pointed to in the code.
- `./mvnw verify` passes with ≥ 70% service-layer line coverage.

## 23. Final Project Summary

| Category | Specification |
|---|---|
| Project domain | Public transportation |
| Language | Java 21 |
| Core concepts | OOP, design patterns, modern Java features |
| Backend | Spring Boot, Spring MVC, Spring Security |
| Frontend | Thymeleaf, HTML, CSS, Bootstrap 5 (no JS required) |
| Database | MySQL 8 with Flyway |
| Data access | Spring Data JPA and Hibernate |
| Architecture | Layered |
| Main users | Passengers, drivers, administrators |
| Project level | Intermediate to advanced |

**Recommended approach:** Build phase by phase using `PHASE_PROMPTS.md`. Finish and test each phase before starting the next, record each checkpoint in `CHECKPOINT.md`, and keep all business rules in Java service classes.
