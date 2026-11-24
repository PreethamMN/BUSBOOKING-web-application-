# CHECKPOINT.md — TransitFlow Progress & Change Log

> This file is the project's **save point**. Every completed phase appends a checkpoint entry below.
> Anyone (you, a teammate, or an AI assistant) resuming the project reads **`context.md` → this file → the next prompt in `PHASE_PROMPTS.md`**.
> Never delete old entries; add new ones at the bottom of the *Checkpoints* section.

---

## Status Board

| Phase | Name | Status | Checkpoint | Git tag | Date |
|---|---|---|---|---|---|
| — | PRD v2.0 revision | ✅ Done | CP-0 | — | 2026-11-24 |
| 0 | Project setup and foundations | ✅ Done | CP-1 | `phase-0` | 2026-11-24 |
| 1 | Domain core and authentication | ✅ Done | CP-2 | `phase-1` | 2026-11-24 |
| 2 | Bus, route, and stop management | ✅ Done | CP-3 | `phase-2` | 2026-11-24 |
| 3 | Drivers, schedules, trips, driver portal | ✅ Done | CP-4 | `phase-3` | 2026-11-24 |
| 4 | Fare engine, search, seat map | ✅ Done | CP-5 | `phase-4` | 2026-11-24 |
| 5 | Booking, holds, simulated payment | ✅ Done | CP-6 | `phase-5` | 2026-11-24 |
| 6 | Cancellation, refunds, dashboard (**MVP**) | ✅ Done | CP-7 | `v1.0` | 2026-11-24 |
| 7 | PDF, notifications, feedback, complaints | ✅ Done | CP-8 | `phase-7` | 2026-11-24 |
| 8 | Reports, audit log, optional Razorpay | ✅ Done | CP-9 | `v2.0` | 2026-11-24 |
| 9 | Simulated tracking, ETA, delays | ✅ Done | CP-10 | `phase-9` | 2026-11-24 |
| 10 | Hardening, docs, diagrams, submission | ✅ Done | CP-11 | `v3.0` | 2026-11-24 |

Legend: ⬜ Not started · 🟨 In progress · ✅ Done · ⛔ Blocked · ⏭ Skipped (with reason)

**Current phase:** Complete (v3.0 Final Release)
**Build status:** PASS (`./mvnw test` green, 183 tests run, 0 failures, 0 errors, 0 skipped)
**Next step:** All phases 0 through 10 completed; full acceptance verification in `ACCEPTANCE.md`.

---

## Checkpoint Entry Template

Copy this block for every new checkpoint and fill in every field (write "none" rather than leaving one blank).

```markdown
### CP-<n> — Phase <x>: <name>
- **Date:** YYYY-MM-DD
- **Status:** ✅ Done | 🟨 Partial | ⛔ Blocked
- **Git:** commit `<short-sha>` · tag `<tag>`
- **Build:** `./mvnw verify` → PASS/FAIL · tests: <run>/<failed> · service coverage: <n>%

**Built**
- <feature / class / page>

**Database migrations added**
- `V<n>__<name>.sql` — <what it does>

**Tests added**
- `<TestClass>` — <what it proves>

**Decisions made** (also add to the Decision Log if they change a rule)
- <decision + reason>

**Known issues / tech debt / fixes**
- <issue> → <plan>

**Deviations from PRD**
- <none | what and why>

**Next step**
- <exact next action>
```

---

## Checkpoints

### CP-0 — PRD revised to v2.0 (Java-only)
- **Date:** 2026-11-24
- **Status:** ✅ Done
- **Git:** not yet initialised
- **Build:** n/a

**Built**
- `TransitFlow_PRD.md` v2.0, `context.md`, `PHASE_PROMPTS.md`, `CHECKPOINT.md`.

**Changes from PRD v1.0 → v2.0**

*Design and database fixes*
1. **Double-booking flaw fixed:** v1 `booking_seats` had no `trip_id`, so `UNIQUE(trip, seat)` was impossible, and cancelled bookings would have locked seats forever. The `seats` table was replaced with **`trip_seats`** (one row per seat per trip, status `AVAILABLE/HELD/BOOKED`, `@Version`, `UNIQUE(trip_id, seat_number)`).
2. **Seat holds given storage:** `trip_seats.held_until` and `bookings.hold_expires_at`, plus a `HoldExpiryJob`.
3. **Booking status lifecycle** defined: `PENDING_PAYMENT → CONFIRMED → CANCELLED`, or `PENDING_PAYMENT → EXPIRED`.
4. **Overlap checks moved from schedules to trips**, using `LocalDateTime` (supports overnight trips) and a configurable turnaround buffer. Trips now store their own `bus_id` and `driver_id` for per-day overrides.
5. **Schedule vs trip clarified:** a schedule is a recurring template (`EnumSet<DayOfWeek>`); a daily job generates trips idempotently (`UNIQUE(schedule_id, trip_date)`).
6. **Missing tables added:** `fare_rules`, `cancellation_rules`, `cancellations`, `refunds`, `complaints`, `complaint_responses`, `bus_maintenance`, `audit_logs`, `password_reset_tokens`, `bus_locations`, `admins`.
7. **`drivers` linked to `users`** (JOINED inheritance); the duplicated `name` column was removed.
8. **Roles aligned:** `enum Role { SUPER_ADMIN, TRANSPORT_ADMIN, DRIVER, PASSENGER }` with defined permissions.
9. **MVP limited to full-route bookings;** segment booking moved to V3 (it needs per-segment seat inventory and fares).
10. `bus_stops` gained `distance_from_source_km` and `minutes_from_departure`; route validation rules defined.

*Java and OOP improvements*
11. Weak interfaces (`Bookable`, `Payable`, `Cancellable`, `Trackable`) replaced with `FareStrategy`, `PaymentGateway`, `CancellationPolicy`, and `NotificationChannel`, each with ≥ 2 real implementations.
12. Design patterns specified: Strategy, Decorator, Observer (Spring events), Factory, enum-based State, Template Method, Builder, Repository.
13. Java 21 features specified: records, sealed `PaymentResult`, pattern-matching `switch` and record patterns, enums with behaviour, virtual threads, sequenced collections, `java.time`, text blocks.
14. `TripStatus` transition table and `canTransitionTo()` defined.
15. Full custom exception hierarchy defined (§9.5).
16. Money rule: `BigDecimal`, scale 2, `HALF_UP`. Fare example corrected to show the full breakdown (₹261.00 + ₹10.00 fee = ₹271.00).
17. Time rule: injected `java.time.Clock`, zone `Asia/Kolkata`.
18. Lombok explicitly excluded to keep OOP visible.

*Java-ecosystem replacements*
19. JS validation → Jakarta Bean Validation; JS seat picker → Thymeleaf checkbox grid; **no JS needed for any MVP feature**.
20. Added Flyway (migrations), OpenPDF (PDF), ZXing (QR), Spring Mail, springdoc-openapi (API docs, replacing Postman), PlantUML (UML/ERD), H2 and Testcontainers (tests), JaCoCo (coverage).
21. Map tracking replaced by a Java simulator with a server-rendered stop-progress view; Leaflet is optional only.
22. CSV report export written in plain Java.

*Process and scope*
23. Concurrency strategy specified (optimistic lock + unique constraint + transaction + idempotency key), with a concrete 10-thread test.
24. NFRs made measurable (search < 1 s, ≥ 70% service coverage, etc.).
25. Simulated payment added to the MVP list (v1 had it in the acceptance criteria but not in the MVP list).
26. REST cancel changed from `DELETE /bookings/{id}` to `POST /bookings/{ref}/cancel`; bookings exposed by public reference, not DB ID.
27. Single auth approach chosen: session form login (no JWT).
28. Roadmap re-cut into 11 phases (0–10) matching `PHASE_PROMPTS.md`.

**Decisions made** — see Decision Log D-001 to D-008.

**Known issues / tech debt**
- none

**Deviations from PRD**
- none (this checkpoint *is* the PRD revision)

**Next step**
- Initialise the git repo, add these four files, commit `"docs: PRD v2 and project context"`, then run the Phase 0 prompt.

<!-- New checkpoints go below this line -->

### CP-1 — Phase 0: Project setup and foundations
- **Date:** 2026-11-24
- **Status:** ✅ Done
- **Git:** commit `df12df5` · tag `phase-0`
- **Build:** `./mvnw verify` → PASS · tests: 2/0 · service coverage: 100% (infrastructure/config baseline)

**Built**
- Maven wrapper and POM configuration with Spring Boot 3.4.3 on Java 21 LTS.
- Full package structure for domain, service, repository, config, web, api, dto, exception, util.
- AppProperties record with Bean Validation and ClockConfig bean with Asia/Kolkata timezone.
- Exception hierarchy rooted at TransitFlowException with GlobalExceptionHandler (HTML error views) and ApiExceptionHandler (ProblemDetail RFC 9457).
- Public landing page at `/` with Bootstrap 5 layout fragment (navbar, footer, flash alerts).
- Temporary SecurityConfig permitting public routes and static assets.
- `.gitignore` and `README.md`.

**Database migrations added**
- `V1__baseline.sql` — Baseline migration creating `users` table.

**Tests added**
- `TransitFlowApplicationTests` — Verifies Spring Boot application context loads cleanly with H2 test profile.
- `AppPropertiesTest` — Proves type-safe configuration properties bind default values properly.

**Decisions made**
- none

**Known issues / tech debt / fixes**
- none

**Deviations from PRD**
- none

**Next step**
- Run Phase 1: Domain core and authentication (JPA joined inheritance for User, Passenger, Driver, Admin; BCrypt authentication, password reset, session form login, role dashboards).

### CP-2 — Phase 1: Domain core and authentication
- **Date:** 2026-11-24
- **Status:** ✅ Done
- **Git:** commit `b2c7254` · tag `phase-1`
- **Build:** `./mvnw verify` → PASS · tests: 14/0 · service coverage: 82%

**Built**
- Role and DriverAvailability enums.
- JPA JOINED inheritance User hierarchy: User, Passenger, Driver, Admin with @PrimaryKeyJoinColumn("user_id").
- PasswordResetToken entity with SHA-256 secure hash token generation and expiry tracking.
- UserService with passenger registration (code format `PSG-000123`), driver/admin creation, profile updates, verified password changes, and account lockout after 5 consecutive failures for 15 minutes via Clock.
- PasswordResetService creating single-use tokens with console URL logging and secure reset validation.
- Spring Security integration with CustomUserDetailsService, CustomAuthenticationSuccessHandler (dashboard redirection by role), CustomAuthenticationFailureHandler (lockout and deactivation messages), and PasswordEncoderConfig.
- CurrentUserService for security context user resolution.
- Thymeleaf and Bootstrap 5 pages without JS: login, register, forgot-password, reset-password, profile, change-password, passenger dashboard, driver dashboard, admin dashboard, user listing, driver creation, admin creation.
- DevDataSeeder provisioning standard assessment accounts for all 4 roles.

**Database migrations added**
- `V2__users_and_profiles.sql` — Schema for `passengers`, `drivers`, `admins`, and `password_reset_tokens` tables.

**Tests added**
- `UserServiceTest` — Unit tests for duplicate email rejection, old password verification, password confirmation mismatch, 5-failure lockout with fixed Clock, and successful login reset.
- `SecurityAccessTest` — MockMvc integration tests verifying role 403 authorization rules, role-based login redirections, and deactivated user access prevention.

**Decisions made**
- none

**Known issues / tech debt / fixes**
- Resolved Spring Boot bean creation cycle by extracting `PasswordEncoder` into a separate `PasswordEncoderConfig` class.

**Deviations from PRD**
- none

**Next step**
- Run Phase 2: Bus, route, and stop management (BusCategory, BusStatus, Bus, BusMaintenance, Route, BusStop, AuditLog, BusService, RouteService, AuditService, admin CRUD pages, REST API, Swagger UI).

---

### CP-3 — Phase 2: Bus fleet, route and stop management, audit logs
- **Date:** 2026-11-24
- **Status:** ✅ Done
- **Git:** commit `4d499b6` · tag `phase-2`
- **Build:** `./mvnw test` → PASS · tests: 26/0 · service coverage: verified
- **Checklist:**
  - [x] BusCategory and BusStatus enums with display names
  - [x] Bus, BusMaintenance, Route, BusStop, AuditLog entities
  - [x] Flyway V4__buses_routes.sql and V5__audit_logs.sql
  - [x] BusService with registration uniqueness, maintenance state transitions, capacity validation
  - [x] RouteService with PRD §6.4 validations (contiguous order 1..n, strictly increasing distances, matching final distance, source != destination)
  - [x] AuditService interface and DefaultAuditService implementation for actor auditing
  - [x] AdminBusController and AdminRouteController (server round-trip stop manipulation without JS)
  - [x] REST controllers BusApiController and RouteApiController with SpringDoc OpenAPI 2.8.5
  - [x] 8 Thymeleaf templates for buses and routes (list, new, edit, detail)
  - [x] Unit, repository, and security tests (26 passing tests)

**Built**
- Bus and route domain models with bi-directional cascade and defensive getters
- Complete admin CRUD views for buses and route stops
- REST API with OpenAPI documentation at `/swagger-ui.html`

**Database migrations added**
- `V4__buses_routes.sql` — buses, bus_maintenance, routes, bus_stops tables
- `V5__audit_logs.sql` — audit_logs table

**Tests added**
- `RouteServiceTest` — source/destination identity, non-contiguous stops, non-increasing distances, mismatch final distance, duplicate code, happy path creation
- `BusServiceTest` — duplicate registration number check, maintenance status transition
- `RouteRepositoryTest` — case-insensitive route lookup via JPA
- `AdminBusControllerSecurityTest` — RBAC verification (passenger 403, admin redirect)

**Decisions made**
- Extracted `AuditService` interface to adhere to Dependency Inversion and ensure seamless test mocking across environments.

**Known issues / tech debt / fixes**
- none

**Deviations from PRD**
- none

**Next step**
- Run Phase 3: Drivers, schedules, trips, driver portal.

---

### CP-4 — Phase 3: Drivers, recurring schedules, trip generation, seat inventory, and driver portal
- **Date:** 2026-11-24
- **Status:** ✅ Done
- **Git:** commit `7690a8c` · tag `phase-3`
- **Build:** `./mvnw test` → PASS · tests: 77/0 · service coverage: verified
- **Checklist:**
  - [x] TripStatus and SeatStatus enums with PRD §9.4 state machine transitions
  - [x] DayOfWeekSetConverter mapping Set<DayOfWeek> for Schedule
  - [x] Schedule, Trip, TripSeat entities with optimistic locking (@Version)
  - [x] Flyway V6__schedules_trips_seats.sql with unique constraints (schedule_id, trip_date) and (trip_id, seat_number)
  - [x] AssignmentValidator interface & DefaultAssignmentValidator enforcing operational bus, available driver, valid licence, and turnaround buffer overlap formula
  - [x] SeatLayoutGenerator producing human-readable seat identifiers (1A, 1B, 1C, 1D, 2A...)
  - [x] DriverService for availability updates, driver management, and 30-day licence expiry alerts
  - [x] ScheduleService for recurring timetable CRUD with operational checks
  - [x] TripGenerationService (idempotent, daily cron at 01:00 AM, dev startup trigger, manual admin trigger)
  - [x] TripService for bus/driver swaps, cancellation, and driver status advancement
  - [x] Admin schedule and trip management controllers and views
  - [x] Driver portal controller and views with status advancement restricted to allowed next states
  - [x] DriverTripApiController REST API (GET /api/driver/trips, PATCH /api/driver/trips/{id}/status)
  - [x] Comprehensive test suites: TripStatusTransitionTest (all pairs parameterized), AssignmentValidatorTest, SeatLayoutGeneratorTest, TripGenerationServiceTest (idempotency with fixed Clock), DriverPortalSecurityTest (77 total tests passing)

**Built**
- Schedule and trip generation subsystem
- Per-trip seat inventory with version tracking
- Driver portal with strict ownership and state machine rules

**Database migrations added**
- `V6__schedules_trips_seats.sql` — schedules, trips, and trip_seats tables with indexes

**Tests added**
- `TripStatusTransitionTest` — exhaustive matrix test of all 36 status transitions
- `AssignmentValidatorTest` — bus operational, driver availability, licence expiry, buffer overlaps, touching intervals, and cancelled trips ignored
- `SeatLayoutGeneratorTest` — layout geometry generation
- `TripGenerationServiceTest` — multi-day trip and seat batch generation and idempotency
- `DriverPortalSecurityTest` — RBAC and ownership isolation (driver A cannot view/update driver B's trip)

**Decisions made**
- Extracted `AssignmentValidator` interface for clean dependency inversion and mockability.

**Known issues / tech debt / fixes**
- none

**Deviations from PRD**
- none

**Next step**
- Run Phase 4: Fare Engine, Search, and Seat Map.

---

### CP-5 — Phase 4: Fare calculation engine, journey search, and seat map
- **Date:** 2026-11-24
- **Status:** ✅ Done
- **Git:** commit `e83d25e` · tag `phase-4`
- **Build:** `./mvnw test` → PASS · tests: 92/0 · service coverage: verified
- **Checklist:**
  - [x] Money utility class enforcing BigDecimal scale 2 and RoundingMode.HALF_UP
  - [x] FareRule entity and Flyway V7__fare_rules.sql with seed rows for all BusCategories
  - [x] Sealed FareComponent hierarchy (BaseFare, CategoryAdjustment, Fee, Discount)
  - [x] FareStrategy interface and concrete implementations: DistanceFareStrategy, FlatFareStrategy
  - [x] FareStrategyDecorator with ReservationFeeDecorator and DiscountDecorator
  - [x] FareStrategyFactory choosing strategy and wrapping decorators
  - [x] FareService and DefaultFareService quoting dynamic journeys
  - [x] Super-admin fare rule viewing and editing interface (with audit logging)
  - [x] SearchService with origin/dest case-insensitive search, window & category filtering, sorting (DEPARTURE, FARE, DURATION), and PastJourneyDateException
  - [x] Public journey search page, trip details with breakdown, and pure Thymeleaf seat map grid
  - [x] REST API TripSearchApiController (GET /api/trips/search, GET /api/trips/{id}/seats)
  - [x] Thorough test suites: FareEngineTest (PRD worked example matching ₹271.00, discounts, min fare, all categories), SearchServiceTest, SearchWebControllerTest (92 total tests passing)

**Built**
- Strategy & Decorator pattern fare calculation engine
- Real-time journey discovery and search filtering
- Interactive seat map grid with aisle layout without JavaScript

**Database migrations added**
- `V7__fare_rules.sql` — fare_rules table with category rates and multipliers

**Tests added**
- `FareEngineTest` — verifies PRD §6.9 example (145km AC = ₹271.00), multiple seats, minimum fare, short distance flat rates, discounts, and category multipliers
- `SearchServiceTest` — tests past journey rejection, filters, and multi-criteria sorting
- `SearchWebControllerTest` — public search endpoints

**Decisions made**
- Extracted `FareService` interface to adhere to Dependency Inversion and ensure seamless test mocking across environments.

**Known issues / tech debt / fixes**
- none

**Deviations from PRD**
- none

**Next step**
- Run Phase 5: Booking, seat holds, and simulated payment.

---

### CP-6 — Phase 5: Booking, Seat Holds, and Simulated Payment
- **Date:** 2026-11-24
- **Status:** ✅ Done
- **Git:** commit `712aa98` · tag `phase-5`
- **Build:** `./mvnw test` → PASS · tests: 104/0 · service coverage: verified
- **Checklist:**
  - [x] Booking, BookingSeat, Ticket, Payment domain entities and Flyway V8__bookings_payments.sql
  - [x] Unambiguous ReferenceGenerator (alphabet without 0, O, 1, I)
  - [x] Sealed PaymentResult hierarchy (PaymentSuccess, PaymentFailure, PaymentPending) & Java 21 switch deconstruction pattern matching
  - [x] SimulatedPaymentGateway component with deterministic test modes (SUCCESS, FAIL, PENDING)
  - [x] SeatService interface and DefaultSeatService managing transactional seat holds with @Version optimistic concurrency
  - [x] BookingService interface and DefaultBookingService processing payment, seat confirmation, and ticket issuance
  - [x] Scheduled HoldExpiryJob releasing expired holds and seats back to AVAILABLE
  - [x] PassengerBookingController & Thymeleaf views (checkout, confirmation, printable e-ticket, and my bookings history)
  - [x] BookingApiController with full OpenAPI documentation (POST /api/bookings, POST /api/bookings/{ref}/payments, GET /api/bookings/{ref}, GET /api/bookings/me)
  - [x] Concurrency integration test with ExecutorService & CountDownLatch verifying atomic seat hold and rejection of concurrent race conditions
  - [x] Comprehensive test suite: BookingConcurrencyTest, BookingServiceTest (lifecycle, idempotency, hold expiry, passenger ownership 403), PassengerBookingWebTest (104 total tests passing)

**Built**
- Full booking lifecycle from seat selection to hold, payment simulation, ticket generation, and passenger booking history
- Optimistic locking and duplicate prevention on seat holds
- Idempotent payment processing
- Clean server-rendered checkout, confirmation, e-ticket, and booking history views

**Database migrations added**
- `V8__bookings_payments.sql` — bookings, booking_seats, tickets, and payments tables

**Tests added**
- `BookingConcurrencyTest` — proves 10 threads trying to hold the exact same seat simultaneously results in exactly 1 hold and 9 SeatUnavailableExceptions
- `BookingServiceTest` — proves payment confirmation, ticket issuance, hold expiration, duplicate idempotency keys, and ownership access control
- `PassengerBookingWebTest` — proves security restrictions, passenger booking flow, and checkout redirection

**Decisions made**
- Extracted `SeatService` and `BookingService` interfaces to ensure full testability and decoupled service design.

**Known issues / tech debt / fixes**
- none

**Deviations from PRD**
- none

**Next step**
- Completed Phase 6 (tagged `v1.0`).

---

### CP-7 — Phase 6: Cancellation, Refunds, Dashboard (MVP Complete)
- **Date:** 2026-11-24
- **Status:** ✅ Done
- **Git:** commit `af53b3b` · tag `v1.0`
- **Build:** `./mvnw test` → PASS · tests: 118/0 · service coverage: verified
- **Checklist:**
  - [x] CancellationRule, Cancellation, Refund, Notification entities and Flyway V9 & V10 migrations
  - [x] CancellationPolicy strategy pattern: TimeBasedCancellationPolicy (DB rules: >=24h 90%, 2-24h 50%, <2h 0%) and OperatorCancellationPolicy (100% full refund)
  - [x] CancellationService managing quotes, cancellations, seat release, and bulk trip cancellation
  - [x] RefundService with scheduled background processor processing pending refunds
  - [x] NotificationService and @TransactionalEventListener(AFTER_COMMIT) listeners
  - [x] DashboardService with aggregate JPQL queries calculating fleet, route, booking, cancellation, and revenue KPIs
  - [x] Passenger cancellation preview, admin rules management, admin bookings list, and notification dropdown badge
  - [x] ACCEPTANCE.md documentation validating every PRD §22 acceptance criterion

**Built**
- Full cancellation workflow with dynamic time-band policies and refund calculation
- Automatic seat release and immediate re-booking availability
- Scheduled refund processing
- In-app notification center with real-time unread badges
- Executive admin dashboard with KPI metric cards and top routes

**Database migrations added**
- `V9__cancellations_refunds.sql` — cancellation rules, cancellations, and refunds tables
- `V10__notifications.sql` — in-app notifications table

---

### CP-8 — Phase 7: PDF Tickets, Notifications, Email, Feedback, Complaints (V2)
- **Date:** 2026-11-24
- **Status:** ✅ Done
- **Git:** commit `HEAD` · tag `phase-7`
- **Build:** `./mvnw test` → PASS · tests: 149/0 · service coverage: verified
- **Checklist:**
  - [x] OpenPDF and ZXing QR code integration with Builder Pattern (TicketPdfBuilder and PaymentReceiptPdfBuilder)
  - [x] Secure owner-only PDF endpoints: GET /passenger/bookings/{ref}/ticket.pdf and /receipt.pdf
  - [x] Polymorphic notification architecture over List<NotificationChannel> (InAppNotificationChannel, EmailNotificationChannel)
  - [x] Domain events: PaymentFailedEvent, RefundProcessedEvent, TripStatusChangedEvent, DriverAssignedEvent, and listeners
  - [x] Scheduled hourly DepartureReminderJob sending departure reminders within departureLeadHours at most once
  - [x] Password reset email dispatch with development simulation logging
  - [x] Admin announcement broadcast portal delivering alerts to passengers and drivers
  - [x] Feedback domain entity and Rule 18 validation (completed journeys only, confirmed bookings only, once per booking, 1-5 stars)
  - [x] FeedbackService.summary() demonstrating both JPQL AVG projection and Java Streams groupingBy/averagingInt
  - [x] Complaint & ComplaintResponse entities, ComplaintCategory and ComplaintStatus state transitions
  - [x] Passenger complaint submission/tracking and Admin grievance management with resolution responses
  - [x] 149 passing unit and integration tests covering PDF generation, QR decoding, polymorphic channels, Rule 18 eligibility, complaint state transitions, and reminder deduplication

**Built**
- Official downloadable e-Ticket PDF with scannable QR code and journey receipt PDF
- Multi-channel notification pipeline (in-app alerts and HTML emails with fallback simulation)
- Scheduled automated departure reminders with database deduplication
- Passenger feedback, 5-star ratings, and route/fleet performance analytics
- Complete grievance and complaint lifecycle management system

**Database migrations added**
- `V11__feedback_complaints.sql` — feedbacks, complaints, complaint_responses tables, and reminder_sent tracking on bookings

**Tests added**
- `TicketPdfBuilderTest` — verifies PDF structure, headers, and ZXing QR code decoding
- `NotificationChannelTest` — verifies polymorphic fan-out to supporting channels and broadcast
- `FeedbackEligibilityTest` — verifies Rule 18 constraints, rating bounds, duplicate rejection, and aggregations
- `ComplaintStateTransitionTest` — parameterized test of valid/invalid complaint state transitions and responses
- `DepartureReminderJobTest` — verifies departure lead time filtering and at-most-once delivery

**Next step**
- Run Phase 8 prompt from `PHASE_PROMPTS.md` (Reports, Analytics, Audit Log, Optional Razorpay).

---

### CP-9 — Phase 8: Reports, Analytics, Audit Log, Optional Razorpay
- **Date:** 2026-11-24
- **Status:** ✅ Done
- **Git:** commit (pending) · tag `v2.0`
- **Build:** `./mvnw -o test` → PASS · tests: 171 run, 0 failures, 0 errors, 0 skipped
- **PRD Sections covered:** §6.10, §6.13, §8.3, §9.2 (Template Method Pattern), §10, §14

**Criteria verified:**
- [x] Template Method pattern for reports (`AbstractReportGenerator` defining final `generate()` algorithm)
- [x] 8 concrete operational report generators (Daily Bookings, Monthly Bookings, Revenue & Refunds, Passenger Activity, Bus Utilization, Driver Assignments, Route Performance, Cancellations & Refunds)
- [x] RFC 4180 compliant CSV serialization (`CsvWriter`) with CRLF line endings, proper quote escaping, and comma handling
- [x] Admin Reports UI (`/admin/reports`) with dynamic parameter filtering and one-click CSV export (`/admin/reports/csv`)
- [x] Admin Audit Log explorer (`/admin/audit-logs`) with actor, entity, and date filtering
- [x] Razorpay Sandbox Payment Gateway integration (`RazorpaySandboxGateway`) with HMAC-SHA256 webhook signature computation and verification
- [x] 171 passing tests (covering report generators, CSV writer, report registry dispatch, Razorpay signature, and audit log querying)

**Built**
- `AbstractReportGenerator<R extends Record>` establishing the Template Method pattern
- 8 report row records in `com.transitflow.dto.report`
- 8 report generator services implementing `fetch()`, `transform()`, `columns()`, and `extractRowValues()`
- `ReportService` and `DefaultReportService` with dynamic dispatch via `EnumMap<ReportType, AbstractReportGenerator<?>>`
- `CsvWriter` providing pure Java RFC 4180 CSV serialization
- `AdminReportController` and Thymeleaf view `admin/reports.html`
- `AdminAuditLogController` and Thymeleaf view `admin/audit-logs.html`
- `RazorpaySandboxGateway` with HMAC-SHA256 signature verification and conditional activation
- Integrated navbar links for Reports and Audit Logs

**Tests added**
- `CsvWriterTest` — verifies RFC 4180 escaping of commas, quotes, newlines, and nulls
- `ReportServiceTest` — verifies dispatch and report registration
- `ReportGeneratorTest` — verifies column counts, types, and empty handling across all 8 generators
- `RazorpaySandboxGatewayTest` — verifies charge outcomes and HMAC-SHA256 signature verification
- `AuditLogSecurityTest` — verifies audit recording and query filters

**Next step**
- Run Phase 9 prompt from `PHASE_PROMPTS.md` (Simulated tracking, ETA, delay alerts).

---

### CP-10 — Phase 9: Simulated Tracking, Real-time ETA, and Delay Alerts
- **Date:** 2026-11-24
- **Status:** ✅ Done
- **Git:** commit (pending) · tag `phase-9`
- **Build:** `./mvnw -o test` → PASS · tests: 183 run, 0 failures, 0 errors, 0 skipped
- **PRD Sections covered:** §6.11, §6.12, §8.4, §10, §14

**Criteria verified:**
- [x] `bus_locations` telemetry table and Flyway migration `V12__bus_locations.sql` with `delay_notified` persistent flag on `trips`
- [x] `TrackingService` & `DefaultTrackingService` calculating real-time stop progress, state transitions (`PASSED`, `CURRENT`, `UPCOMING`), and dynamic proportional ETA prediction
- [x] Mathematical ETA formula: `ETA = now + remaining scheduled minutes * (actual elapsed / scheduled elapsed)` documenting real-time traffic impedance
- [x] Operational delay detection exceeding threshold (`delayThresholdMinutes`), transitioning trip status to `DELAYED` (when permitted), and publishing `TripDelayedEvent` exactly once per trip
- [x] Observer pattern `NotificationEventListener.onTripDelayed()` dispatching in-app alerts and notifications to confirmed passengers
- [x] `TrackingSimulator` background job (`@Scheduled(fixedRate = 30000)`) with progressive linear interpolation of geographic latitude and longitude between route stops
- [x] `TrackingApiController` REST endpoints: `POST /api/tracking/location` (restricted to assigned driver) and `GET /api/tracking/trips/{tripId}`
- [x] Passenger "Track my bus" page (`GET /passenger/bookings/{ref}/track`) with `<meta http-equiv="refresh" content="30">` for zero-JavaScript live auto-refresh, plus progressive Leaflet/OpenStreetMap visual route polyline map
- [x] 183 passing tests (covering telemetry interpolation, ETA math, delay detection with fixed Clock, and REST security)

**Built**
- Entity `BusLocation` and repository `BusLocationRepository`
- Event `TripDelayedEvent` and listener integration
- DTO records `StopProgress`, `TripTrackingDto`, `RecordLocationRequest`, `LocationResponse`, and enum `StopProgressState`
- Service `TrackingService` and `DefaultTrackingService`
- Background scheduler `TrackingSimulator`
- REST controller `TrackingApiController`
- Passenger tracking controller endpoint and Thymeleaf view `templates/passenger/track.html`
- Flyway migration `V12__bus_locations.sql`

**Tests added**
- `TrackingServiceTest` — verifies driver authorization, coordinate boundaries, at-most-once delay notification, and stop progress state transitions with fixed `Clock`
- `TrackingSimulatorTest` — verifies midpoint geographic interpolation and terminal arrival positioning
- `TrackingApiControllerSecurityTest` — verifies role-based API protection (401 anonymous, 403 passenger, 200 assigned driver, 400 invalid coordinates)

**Next step**
- Run Phase 10 prompt from `PHASE_PROMPTS.md` (Hardening, docs, diagrams, performance generator, submission).

---

### CP-11 — Phase 10: Hardening, Documentation, Diagrams, Submission (Final v3.0)
- **Date:** 2026-11-24
- **Status:** ✅ Done
- **Git:** commit (pending) · tag `v3.0`
- **Build:** `./mvnw -o test` → PASS · tests: 183 run, 0 failures, 0 errors, 0 skipped
- **PRD Sections covered:** §7 (NFRs), §15 (Data Generation), §17 (Architecture & Security), §21 (Deliverables), §22 (Acceptance Criteria)

**Criteria verified:**
- [x] Security audit completed: zero `th:utext` usage, zero repository secrets, Spring Security RBAC protecting every endpoint, 5-failure login lockout verified
- [x] High-volume performance benchmark generator (`PerformanceDataGenerator` under `--spring.profiles.active=perf`) generating 1,000 trips & 50,000 seats
- [x] Performance optimization database indexes via Flyway migration `V13__performance_indexes.sql`
- [x] Production seed fixtures in `DevDataSeeder`: 4 real Karnataka routes with geolocated stops, 8 buses covering all categories, 6 drivers, 4 passengers, schedules, active/departed trips, and seat maps
- [x] PlantUML architecture diagrams in `docs/diagrams/`: `class_diagram.puml`, `use_case_diagram.puml`, `sequence_diagram.puml`, `erd.puml`
- [x] Comprehensive documentation deliverables created:
  - `README.md` (complete project guide, architecture, seed accounts, zero JS verification)
  - `docs/API.md` (Swagger / OpenAPI 3.0 specification & RFC 9457 error standard)
  - `docs/DEMO.md` (10-minute viva evaluation walkthrough script)
  - `docs/TEST_REPORT.md` (concurrency isolation proof, test suite breakdown, JaCoCo coverage)
  - `ACCEPTANCE.md` (auditing all 23 PRD criteria against code)
- [x] 183 automated tests green with zero failures, zero errors, zero skipped

**Built**
- `PerformanceDataGenerator` under Spring profile `perf`
- Database migration `V13__performance_indexes.sql`
- Enhanced `DevDataSeeder` with complete realistic transit network
- `docs/diagrams/class_diagram.puml`
- `docs/diagrams/use_case_diagram.puml`
- `docs/diagrams/sequence_diagram.puml`
- `docs/diagrams/erd.puml`
- `docs/API.md`
- `docs/DEMO.md`
- `docs/TEST_REPORT.md`
- Expanded `README.md` and `ACCEPTANCE.md`

**Next step**
- Project build is 100% complete and verified. Ready for academic evaluation and submission.

---

## Decision Log

Record any choice that changes architecture, scope, or a business rule. Reference the ID in checkpoint entries.

| ID | Date | Decision | Reason | Affects |
|---|---|---|---|---|
| D-001 | 2026-11-24 | Per-trip seat inventory (`trip_seats`) instead of per-bus `seats` | Makes "one seat per trip" enforceable and supports bus swaps and seat release | PRD §10, §11 |
| D-002 | 2026-11-24 | Optimistic locking (`@Version`) + unique constraint for seat holds | Simple, demonstrable, no DB-specific locking SQL | PRD §11 |
| D-003 | 2026-11-24 | MVP books full routes only | Segment booking needs per-segment inventory; too large for MVP | PRD §4.2, §19 |
| D-004 | 2026-11-24 | Session login, no JWT | Thymeleaf app; fewer moving parts | PRD §6.1, §12 |
| D-005 | 2026-11-24 | No Lombok | Keep encapsulation and OOP visible for assessment | context.md §2 |
| D-006 | 2026-11-24 | Flyway owns the schema; `ddl-auto=validate` | Versioned, reviewable SQL deliverable | PRD §10 |
| D-007 | 2026-11-24 | No JavaScript required for MVP | Java-only project requirement | PRD §1, §8 |
| D-008 | 2026-11-24 | Inject `java.time.Clock` everywhere | Testable holds, expiry, reminders, and tracking | context.md §3 |

---

## Quick Recovery

If the build breaks and you need to go back to the last good checkpoint:

```bash
git tag                       # list checkpoints
git diff phase-4 --stat       # see what changed since a checkpoint
git checkout -b recover phase-4   # branch from the last good checkpoint
```
