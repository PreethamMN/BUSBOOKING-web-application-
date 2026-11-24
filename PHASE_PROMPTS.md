# PHASE_PROMPTS.md — Phase-by-Phase Build Prompts for TransitFlow

These prompts are written to be pasted, **one at a time**, into an AI coding assistant (Claude Code, Cursor, Copilot Chat, etc.) working inside your project folder. You can also follow them yourself as a task list.

## How to use

1. Put `TransitFlow_PRD.md`, `context.md`, `CHECKPOINT.md` and this file in the project root before Phase 0.
2. Start **every** session with the **Session Start Prompt** below.
3. Paste one phase prompt. Let it finish. Run `./mvnw verify` yourself and click through the app.
4. Only when everything passes, run the **Checkpoint Prompt** (or let the phase prompt do it), commit, and tag.
5. If something breaks, use the **Fix Prompt**. If you come back after a break, use the **Resume Prompt**.

> Tip: Each phase is sized to be finished in one or two sittings. If the assistant tries to do work from a later phase, tell it to stop and stick to the current phase.

---

## ▶ Session Start Prompt (use at the beginning of every session)

```
You are working on TransitFlow, a Java 21 / Spring Boot OOP academic project.
Before doing anything:
1. Read context.md fully and follow every rule in it.
2. Read CHECKPOINT.md to see which phases are complete and what the "Next step" is.
3. Read only the PRD sections relevant to the current phase in TransitFlow_PRD.md.
Then summarise in 5 bullet points: current phase, what is done, open issues, what you will do next, and any rule from context.md you must be careful about. Do not write code yet.
```

---

## Phase 0 — Project Setup and Foundations

```
Phase 0 of TransitFlow. Follow context.md strictly. Scope: project skeleton only, no business features.

Tasks:
1. Create a Maven project (with Maven Wrapper) for Java 21, group com.transitflow, artifact transitflow, using the current stable Spring Boot.
   Dependencies: web, thymeleaf, thymeleaf-extras-springsecurity6, security, data-jpa, validation, mysql-connector-j, flyway-core, flyway-mysql,
   webjars bootstrap 5, h2 (test), spring-boot-starter-test, spring-security-test, testcontainers mysql + junit-jupiter (test).
   Add the JaCoCo plugin bound to `verify`. Do NOT add Lombok.
2. Create the full package structure from context.md §4 (empty package-info.java files are fine).
3. Config:
   - application.yml with the transitflow.* properties from PRD §16, spring.threads.virtual.enabled=true, jpa.hibernate.ddl-auto=validate, open-in-view=false, hibernate.jdbc.time_zone=Asia/Kolkata.
   - application-dev.yml (local MySQL, credentials from env vars DB_USERNAME/DB_PASSWORD), application-test.yml (H2 in MySQL mode).
   - record AppProperties bound with @ConfigurationProperties("transitflow") and @Validated.
   - A Clock bean using ZoneId from AppProperties.
4. Flyway: V1__baseline.sql that creates only the `users` table for now (columns per PRD §10).
5. Exception package: abstract TransitFlowException and the hierarchy from PRD §9.5 (classes only), GlobalExceptionHandler (renders templates/error/*.html) and ApiExceptionHandler (returns ProblemDetail).
6. Thymeleaf layout fragment (header with navbar, footer, flash messages) and a public home page at "/".
7. Temporary SecurityConfig permitting "/", static resources and webjars; everything else authenticated.
8. .gitignore (target/, .idea/, application-local.yml, *.iml), README.md with setup/run steps.
9. Tests: context-loads test on the test profile; a test that AppProperties binds the default values.

Done when: `./mvnw verify` passes, `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev` starts and "/" renders with Bootstrap styling.
Finally, append a "Checkpoint 1 — Phase 0" entry to CHECKPOINT.md using the template in that file, and update the Status Board.
```

---

## Phase 1 — Domain Core and Authentication

```
Phase 1 of TransitFlow. Read context.md and CHECKPOINT.md first. PRD sections: §5, §6.1, §6.2, §9.4, §15.

Tasks:
1. Enum Role { SUPER_ADMIN, TRANSPORT_ADMIN, DRIVER, PASSENGER }.
2. Entities with JPA JOINED inheritance: abstract User (id, fullName, email, passwordHash, role, active, failedLoginAttempts, lockedUntil, createdAt, updatedAt; abstract String dashboardPath()),
   Passenger (passengerCode, phone), Driver (phone, licenceNumber, licenceExpiry, availability — enum DriverAvailability), Admin.
   Encapsulate: methods deactivate(), activate(), changePasswordHash(..) package-private or used only via UserService.
3. Flyway V2__users_and_profiles.sql: passengers, drivers, admins, password_reset_tokens tables with constraints from PRD §10.
4. UserService: registerPassenger (unique email, BCrypt, generate passengerCode PSG-000123 format), createDriver and createAdmin (admin only),
   updateProfile, changePassword (verify old), activate/deactivate, login lockout (5 failures → 15 min, using the Clock bean).
5. PasswordResetService: create token (random 32 bytes, store SHA-256 hash, 30-min expiry, single use), log the reset link to console (email comes in Phase 7), reset password.
6. Spring Security: UserDetailsService backed by User; form login at /login; custom AuthenticationSuccessHandler redirecting by user.dashboardPath();
   URL rules /admin/** → SUPER_ADMIN or TRANSPORT_ADMIN, /driver/** → DRIVER, /passenger/** → PASSENGER; enable method security; CSRF on.
7. CurrentUserService to fetch the logged-in User entity.
8. Pages (Thymeleaf + Bootstrap, no JS): login, register, forgot-password, reset-password, profile, change-password, and placeholder dashboards for passenger, driver, admin.
   Admin page to list users and create drivers/admins, and to activate/deactivate accounts.
9. Form DTOs as records with Bean Validation (email format, password min 8, phone pattern).
10. Flyway V3__seed_dev_users.sql OR a dev-profile CommandLineRunner that seeds the accounts in context.md §11 (prefer the runner so passwords are BCrypt-hashed in Java).
11. Tests: UserService unit tests (duplicate email, wrong old password, lockout after 5 failures with fixed Clock),
    MockMvc tests (passenger gets 403 on /admin/**, login redirects each role to the right dashboard, deactivated user cannot log in).

Done when: all four seed users can log in and land on their own dashboard, and `./mvnw verify` is green.
Append "Checkpoint 2 — Phase 1" to CHECKPOINT.md and update the Status Board.
```

---

## Phase 2 — Bus, Route, and Stop Management

```
Phase 2 of TransitFlow. Read context.md and CHECKPOINT.md first. PRD sections: §6.3, §6.4, §10, §14 rules 1 and 10.

Tasks:
1. Enums BusCategory (with displayName), BusStatus.
2. Entities: Bus (registrationNumber, category, capacity, seatsPerRow, amenities, status; methods markUnderMaintenance(), markOperational(), deactivate(), isOperational()),
   BusMaintenance, Route (code, source, destination, distanceKm, estDurationMinutes, active, @OneToMany ordered stops — List<BusStop> with @OrderBy("stopOrder")),
   BusStop (stopName, stopOrder, distanceFromSourceKm, minutesFromDeparture, latitude, longitude).
3. Flyway V4__buses_routes.sql with all constraints and indexes from PRD §10.
4. BusService: create, update, deactivate, change status, add maintenance record (starting maintenance sets status UNDER_MAINTENANCE), list with filters.
   Duplicate registration → ConflictException.
5. RouteService: create/update route with stops in one request; validation per PRD §6.4 (contiguous order, strictly increasing distance, last stop distance == route distance, source != destination) throwing InvalidRouteException;
   search routes by source/destination (case-insensitive); deactivate.
   Use route.getStops().getFirst()/getLast() (Java 21 sequenced collections) where appropriate.
6. Admin pages: bus list/create/edit/detail (with maintenance history), route list/create/edit/detail.
   Route form edits stops as indexed rows (stops[0].stopName, …) with "add row" done by a server round-trip button (no JS).
7. REST: GET/POST/PUT /api/buses, GET/POST /api/routes (admin-only where per PRD §12). Add springdoc-openapi so /swagger-ui.html works.
8. Every create/update/deactivate on bus or route writes an audit entry — for now create an AuditLog entity + V5__audit_logs.sql and a simple AuditService.record(actor, action, entityType, entityId, details).
9. Tests: RouteService validation unit tests (each invalid case), BusService duplicate registration test, @DataJpaTest for route search, MockMvc: passenger cannot POST /admin/buses.

Done when: an admin can create 3 buses of different categories and 2 routes with stops via the UI, and `./mvnw verify` is green.
Append "Checkpoint 3 — Phase 2" to CHECKPOINT.md and update the Status Board.
```

---

## Phase 3 — Drivers, Schedules, Trips, and Driver Portal

```
Phase 3 of TransitFlow. Read context.md and CHECKPOINT.md first. PRD sections: §6.5, §6.6, §13.3, §14 rules 3, 4, 11, 15, 16, 17, 20.

Tasks:
1. Enums TripStatus (with canTransitionTo exactly as in PRD §9.4) and SeatStatus.
2. Entities: Schedule (route, defaultBus, defaultDriver, departureTime LocalTime, daysOfWeek stored via an AttributeConverter<EnumSet<DayOfWeek>, String> as "MON,WED,FRI", validFrom, validTo, active),
   Trip (schedule, route, bus, driver, tripDate, departureAt, arrivalAt, status; method changeStatus(next) that throws InvalidTripStatusTransitionException),
   TripSeat (trip, seatNumber, status, heldUntil, bookingId nullable, @Version version; methods hold(..), book(), release(), isAvailableAt(LocalDateTime now)).
3. Flyway V6__schedules_trips_seats.sql with UNIQUE(schedule_id, trip_date), UNIQUE(trip_id, seat_number) and the indexes from PRD §10.
4. DriverService: list/update drivers, change availability, list licences expiring within 30 days.
5. AssignmentValidator (one class, unit-testable): checks bus operational, driver AVAILABLE, licence valid on trip date,
   and no overlap for bus or driver using the formula in context.md §6 rule 2 with turnaroundBufferMinutes. Throws the specific exceptions.
6. ScheduleService: create/update/deactivate schedules (validate default bus/driver).
7. TripGenerationService: for each active schedule and each date in [today, today+generateDaysAhead] matching daysOfWeek and validity, create the Trip if missing (idempotent),
   compute arrivalAt = departureAt + route.estDurationMinutes (handles overnight), run AssignmentValidator (on conflict, log and skip that trip, collect warnings),
   and create TripSeats from bus capacity/seatsPerRow using a SeatLayoutGenerator (1A,1B,1C,1D,2A…).
   TripGenerationJob runs it daily at 01:00 via @Scheduled(cron) and also on application start in the dev profile. Admin page button "Generate trips now".
8. TripService: list trips by date/route/bus/driver; reassign bus (capacity rule 20) or driver (with validator); cancel trip (status → CANCELLED; booking handling is added in Phase 6 — leave a TODO with a clear comment);
   changeStatus by driver — only the assigned driver (ownership check) and only valid transitions.
9. Pages: admin schedule CRUD, admin trip list with filters and reassign/cancel actions, driver dashboard (today + upcoming trips), driver trip detail with route stops and status-change buttons showing only allowed next statuses.
10. REST: GET /api/driver/trips, PATCH /api/driver/trips/{id}/status.
11. Tests: TripStatus transition table (parameterized test covering every pair), AssignmentValidator overlap cases (touching, buffer, overnight, cancelled trip ignored),
    TripGenerationService idempotency with fixed Clock, SeatLayoutGenerator output, MockMvc: driver cannot update another driver's trip.

Done when: creating a schedule generates trips with seats, conflicting assignments are rejected with clear messages, a driver can move a trip SCHEDULED → BOARDING → DEPARTED → COMPLETED, and `./mvnw verify` is green.
Append "Checkpoint 4 — Phase 3" to CHECKPOINT.md and update the Status Board.
```

---

## Phase 4 — Fare Engine, Search, and Seat Map

```
Phase 4 of TransitFlow. Read context.md and CHECKPOINT.md first. PRD sections: §6.7, §6.8 (seat grid only), §6.9 (fare engine only), §9.2.

Tasks:
1. Entity FareRule + Flyway V7__fare_rules.sql with seed rows for every BusCategory (ORDINARY 1.0, EXPRESS 1.1, AC 1.2, NON_AC 1.0, ELECTRIC 1.15, SLEEPER 1.5; rate 1.50/km; fee 10.00; min fare 20.00).
2. Fare engine in service/fare (document the pattern in Javadoc of each type):
   - sealed interface FareComponent permits BaseFare, CategoryAdjustment, Fee, Discount (records).
   - record FareBreakdown(List<FareComponent> components, BigDecimal perSeat, int seats, BigDecimal total).
   - interface FareStrategy { FareBreakdown calculate(FareContext ctx); } where FareContext is a record (distanceKm, category, seats, rule).
   - DistanceFareStrategy and FlatFareStrategy; abstract FareStrategyDecorator; ReservationFeeDecorator; DiscountDecorator (percentage, optional).
   - FareStrategyFactory chooses the strategy (flat for routes < 10 km, else distance) and wraps decorators.
   - FareService.quote(trip, seats) loads the active FareRule for the bus category.
   - Use a small Money util for BigDecimal scale 2 HALF_UP.
3. SUPER_ADMIN page to view/edit fare rules (with audit log entry).
4. SearchService.search(BusSearchRequest record): trips on the date where route source/destination match (case-insensitive), status SCHEDULED or DELAYED, departureAt after now (Clock), with available seat count;
   filters: category, departure window enum (MORNING 05–12, AFTERNOON 12–17, EVENING 17–21, NIGHT 21–05); sort: DEPARTURE, FARE, DURATION.
   Return List<TripSearchResult> records. Use a JPQL query with a constructor/record projection for seat counts (no N+1).
   Past date → PastJourneyDateException.
5. Passenger pages: search form (GET /search?source=&destination=&date=&category=&window=&sort=), results table, trip detail (stops, bus amenities, fare breakdown for 1 seat),
   seat map page rendering a grid of checkboxes from List<SeatView> (seatNumber, status) — HELD/BOOKED disabled, aisle gap after half of seatsPerRow. Pure Thymeleaf, no JS.
6. REST: GET /api/trips/search, GET /api/trips/{id}/seats.
7. Tests: fare unit tests including the PRD example — 145 km, AC, 1 seat must equal 271.00; min fare applies; discount; multiple seats.
   Parameterized test per category. SearchService tests (filters, sorting, past date, excludes full/cancelled trips). MockMvc: search page renders results.

Done when: a passenger can search, see correct fares, and view the seat map for a trip, and `./mvnw verify` is green.
Append "Checkpoint 5 — Phase 4" to CHECKPOINT.md and update the Status Board.
```

---

## Phase 5 — Booking, Seat Holds, and Simulated Payment

```
Phase 5 of TransitFlow. This is the most important phase. Read context.md and CHECKPOINT.md first. PRD sections: §6.8, §6.9 (payments), §11, §14 rules 5, 6, 7, 12, 13, 14, 19.

Tasks:
1. Enums BookingStatus, PaymentStatus, PaymentMethod.
2. Entities: Booking (reference, passenger, trip, status, totalAmount, holdExpiresAt, @OneToMany(cascade=ALL, orphanRemoval=true) bookingSeats; methods confirm(), expire(), cancel(), isHoldExpired(now)),
   BookingSeat (tripSeat, seatNumber, fare snapshot), Ticket (ticketNumber, issuedAt), Payment (amount, method, status, gatewayReference, idempotencyKey, paidAt).
3. Flyway V8__bookings_payments.sql per PRD §10 (all unique constraints).
4. ReferenceGenerator: "TF-" + 6 chars from SecureRandom over alphabet without 0/O/1/I; retry on collision.
5. SeatService.holdSeats(tripId, seatNumbers, passenger) — @Transactional: validate trip bookable (status, not departed), seat count ≤ maxSeatsPerBooking,
   load TripSeats, verify each isAvailableAt(now), create Booking PENDING_PAYMENT with fare snapshots from FareService, call tripSeat.hold(bookingId, now + holdMinutes).
   Catch ObjectOptimisticLockingFailureException and DataIntegrityViolationException → SeatUnavailableException. Exactly as PRD §11.
6. Payments: sealed interface PaymentResult permits PaymentSuccess(String reference, BigDecimal amount), PaymentFailure(String reason), PaymentPending(String reference).
   interface PaymentGateway { PaymentResult charge(PaymentRequest request); } and SimulatedPaymentGateway (the request carries a "simulateOutcome" field: SUCCESS/FAIL).
   Select the gateway via @ConditionalOnProperty(transitflow.payment.gateway).
7. BookingService.pay(reference, PaymentForm, passenger) — @Transactional: ownership check, idempotency check (existing payment with same key → return it),
   reject if hold expired (HoldExpiredException), call gateway, then `switch (result)` with record patterns:
   success → payment SUCCESS, seats book(), booking.confirm(), create Ticket, publish BookingConfirmedEvent; failure → payment FAILED, booking stays pending; pending → record PENDING.
8. HoldExpiryJob (@Scheduled every 60 s): expire PENDING_PAYMENT bookings with holdExpiresAt < now, release their seats.
9. Pages: seat-map form posts to /passenger/bookings (hold), checkout page (fare breakdown, hold countdown shown as "expires at HH:mm", payment method radio, simulate success/fail radio, hidden idempotency key),
   confirmation page, ticket page (HTML ticket with reference, trip, seats, fare), "My bookings" list (upcoming / past).
10. REST: POST /api/bookings, POST /api/bookings/{ref}/payments, GET /api/bookings/{ref}, GET /api/bookings/me.
11. Tests:
    - CONCURRENCY TEST (integration, Testcontainers MySQL profile "it"): 10 threads via ExecutorService + CountDownLatch start together and hold seat 1A on the same trip; assert exactly 1 success and 9 SeatUnavailableException; assert DB has exactly one HELD row for 1A.
    - Payment success confirms booking and creates ticket; failure keeps PENDING_PAYMENT; duplicate idempotency key does not create a second payment.
    - Expired hold: with fixed Clock advanced 11 minutes, HoldExpiryJob releases seats and pay() throws HoldExpiredException.
    - Ownership: passenger B cannot view/pay passenger A's booking (403).
    - Max seats exceeded, past trip, cancelled trip rejected.

Done when: the full flow search → seats → hold → pay → ticket works in the browser, the concurrency test passes, and `./mvnw verify` is green.
Append "Checkpoint 6 — Phase 5" to CHECKPOINT.md and update the Status Board.
```

---

## Phase 6 — Cancellation, Refunds, History, Basic Dashboard (MVP complete)

```
Phase 6 of TransitFlow. Read context.md and CHECKPOINT.md first. PRD sections: §6.10, §6.13 (metrics only), §14 rules 8 and 9, §22.

Tasks:
1. Entities: CancellationRule, Cancellation (UNIQUE booking), Refund (status enum RefundStatus PENDING/PROCESSED/FAILED). Flyway V9__cancellations_refunds.sql with seed rules (≥24h 90%, 2–24h 50%, <2h 0%).
2. interface CancellationPolicy { CancellationQuote quote(Booking b, LocalDateTime now); } with TimeBasedCancellationPolicy (reads rules from DB) and OperatorCancellationPolicy (always 100%).
   record CancellationQuote(boolean allowed, BigDecimal refundAmount, BigDecimal chargeAmount, String reason).
3. CancellationService:
   - quote(reference, user) and cancel(reference, reason, user) — @Transactional: ownership or admin, booking must be CONFIRMED, policy must allow,
     booking.cancel(), release seats, save Cancellation and Refund(PENDING), publish BookingCancelledEvent.
   - cancelAllForTrip(trip) used by TripService.cancelTrip (resolve the Phase 3 TODO): every CONFIRMED booking → OperatorCancellationPolicy (100%), every PENDING one → EXPIRED.
4. RefundService with a simulated processor (@Scheduled every 2 min marks PENDING refunds PROCESSED and the original payment REFUNDED when fully refunded).
5. SUPER_ADMIN page to edit cancellation rules (audit-logged).
6. Passenger pages: cancellation preview (shows refund and charge) → confirm; booking history with tabs Upcoming / Completed / Cancelled; refund status shown on the booking.
7. Admin: bookings list with filters (date, route, status, reference search) and admin-initiated cancellation.
8. InAppNotificationChannel (minimal for MVP): Notification entity + V10__notifications.sql; @TransactionalEventListener(AFTER_COMMIT) listeners for BookingConfirmedEvent, BookingCancelledEvent, trip cancellation; unread count badge in navbar; notifications page with "mark as read".
9. DashboardService returning a record of metrics from PRD §6.13 (passengers, buses/operational, active drivers, routes, today's trips, bookings & cancellations today/month, revenue today/month net of refunds, top 5 routes, licences expiring in 30 days).
   Use aggregate JPQL queries projected into records. Admin dashboard page shows them as Bootstrap cards and tables.
10. Tests: policy band boundaries (exactly 24h, exactly 2h, 1h59m), cancel releases seats and seat can be re-booked, double cancel rejected, operator trip cancel refunds 100%, refund processor, dashboard numbers against a known dataset.
11. Walk through every bullet of PRD §22 Acceptance Criteria and write a short ACCEPTANCE.md listing each criterion with "PASS — how verified (test name or manual step)".

Done when: all MVP acceptance criteria pass and `./mvnw verify` is green.
Append "Checkpoint 7 — Phase 6 (MVP v1.0)" to CHECKPOINT.md, update the Status Board, commit, and tag v1.0.
```

---

## Phase 7 — PDF Tickets, Notifications, Email, Feedback, Complaints (V2)

```
Phase 7 of TransitFlow. Read context.md and CHECKPOINT.md first. PRD sections: §6.2, §6.8 (PDF), §6.12, §6.14.

Tasks:
1. Add OpenPDF and ZXing dependencies.
   TicketPdfBuilder (Builder pattern) producing a PDF with booking reference, passenger, trip, stops, seats, fare breakdown, and a QR code encoding the reference (ZXing → PNG → OpenPDF Image).
   Also a payment receipt PDF. Endpoints: GET /passenger/bookings/{ref}/ticket.pdf and /receipt.pdf (owner only, Content-Disposition attachment).
2. Notifications: interface NotificationChannel { boolean supports(NotificationType t); void send(Notification n); }.
   NotificationService fans out to all channels (polymorphism over List<NotificationChannel>).
   Add EmailNotificationChannel using spring-boot-starter-mail + Thymeleaf email templates; enabled by property; dev profile uses a log-only fake mail sender.
   Events to cover: booking confirmed, payment failed, cancellation, refund processed, trip status changed (DELAYED/CANCELLED), driver assigned, admin announcement.
3. DepartureReminderJob: hourly, sends reminders for confirmed bookings departing in `departureLeadHours`, at most once (flag on booking).
4. Password reset now emails the link (keep console log in dev).
5. Admin announcements page: send a message to all passengers / all drivers (in-app + email).
6. Feedback: entity + V11 migration; only for COMPLETED trips on own CONFIRMED bookings, once per booking (rule 18); 1–5 rating + comment.
   FeedbackService.summary(): average rating per route and per bus (Java Streams groupingBy/averagingInt over a projection, or SQL AVG — show one of each).
7. Complaints: Complaint + ComplaintResponse entities + migration; enums ComplaintCategory/ComplaintStatus with allowed transitions; passenger submit/list; admin list/filter/respond/change status; full history shown.
8. Tests: PDF builder produces non-empty PDF whose text contains the reference (use OpenPDF's PdfReader/PdfTextExtractor), QR decodes back to reference (ZXing reader),
   NotificationService calls all supporting channels (Mockito), feedback eligibility rules, complaint transitions, reminder sent once.

Done when: tickets download as PDF with a scannable QR, notifications appear in-app (and in logs as email), feedback and complaints work end to end, `./mvnw verify` is green.
Append "Checkpoint 8 — Phase 7" to CHECKPOINT.md and update the Status Board.
```

---

## Phase 8 — Reports, Analytics, Audit Log, Optional Razorpay (V2 complete)

```
Phase 8 of TransitFlow. Read context.md and CHECKPOINT.md first. PRD sections: §6.13 (reports), §9.2 Template Method, §15 audit.

Tasks:
1. abstract class AbstractReportGenerator<R extends Record> with a final template method generate(ReportFilter filter) → ReportResult<R>
   calling abstract fetch(filter), optional transform(rows), and columns(); plus renderCsv(ReportResult) implemented in the base class with a small CsvWriter util (proper quoting/escaping, no external library).
2. Concrete generators: DailyBookingsReport, MonthlyBookingsReport, RevenueReport (gross, refunds, net), PassengerActivityReport, BusUtilizationReport, DriverAssignmentReport, RoutePerformanceReport (bookings, occupancy %, revenue, avg rating), CancellationRefundReport.
   Each row type is a record. Use a ReportType enum and a ReportService that looks generators up from a Map<ReportType, AbstractReportGenerator<?>> built from injected beans.
3. Reports page: choose type + date range → HTML table + "Download CSV". Use a pattern-matching switch on ReportType for page titles/descriptions.
4. Audit log viewer for SUPER_ADMIN: filter by actor, entity type, date; ensure all admin mutations from earlier phases are audited (add any missing).
5. (Optional) RazorpaySandboxGateway implementing PaymentGateway, activated with transitflow.payment.gateway=razorpay; keys from env vars; verify the payment signature (HMAC-SHA256 in Java) before marking paid. Skip if time is short and record that in CHECKPOINT.md.
6. Tests: each report against a fixed dataset (@DataJpaTest or integration), CSV escaping (commas, quotes, newlines), occupancy math, audit entries created for bus create and fare rule change.

Done when: every report renders and exports correctly, the audit log is complete, and `./mvnw verify` is green.
Append "Checkpoint 9 — Phase 8 (v2.0)" to CHECKPOINT.md, update the Status Board, commit, and tag v2.0.
```

---

## Phase 9 — Simulated Tracking, ETA, Delay Alerts (V3)

```
Phase 9 of TransitFlow. Read context.md and CHECKPOINT.md first. PRD section: §6.11.

Tasks:
1. BusLocation entity + migration. Ensure seed routes have latitude/longitude on stops.
2. TrackingSimulator (@Scheduled every 30 s, enabled by transitflow.tracking.simulator-enabled): for each DEPARTED trip, compute expected progress from elapsed time vs minutesFromDeparture,
   add a configurable random delay factor, interpolate lat/long between the last passed stop and the next, and save a BusLocation.
3. TrackingService: latest location per trip; StopProgress records (stopName, state PASSED/CURRENT/UPCOMING, scheduledTime, estimatedTime);
   ETA per remaining stop = now + remaining scheduled minutes × (actual elapsed / scheduled elapsed) — document the formula.
   If delay > delayThresholdMinutes → set trip DELAYED via changeStatus (if the transition is allowed) and publish TripDelayedEvent (notifies booked passengers once).
4. POST /api/tracking/location (driver role, assigned trip only, validated lat/long ranges); GET /api/tracking/trips/{tripId}.
5. Passenger "Track my bus" page from an upcoming booking: server-rendered stop progress list with last-updated time; use a <meta http-equiv="refresh" content="30"> for auto refresh (still no JS).
6. (Optional) A Leaflet map fragment on the same page — the only JS in the project; keep it isolated in one template fragment and make the page fully usable without it.
7. Tests: progress/ETA calculation with fixed Clock at several points, delay detection triggers once, driver cannot post location for another driver's trip.

Done when: with the simulator enabled, a departed trip shows moving progress and ETAs, delays are flagged and notified, and `./mvnw verify` is green.
Append "Checkpoint 10 — Phase 9" to CHECKPOINT.md and update the Status Board.
```

---

## Phase 10 — Hardening, Documentation, Diagrams, Submission

```
Phase 10 of TransitFlow. Read context.md and CHECKPOINT.md first. PRD sections: §7, §15, §17, §21, §22.

Tasks:
1. Security review: confirm every controller method is covered by URL or @PreAuthorize rules; add MockMvc tests for any gap; confirm no th:utext on user content; confirm no secrets in the repo; add login lockout test if missing.
2. Performance: create a dev data generator (CommandLineRunner, profile "perf") making 1,000 trips / 50,000 trip seats; measure search and booking time with simple timing logs; add missing indexes via a new Flyway migration if NFR targets in PRD §7 are not met.
3. Coverage: run ./mvnw verify, open target/site/jacoco; raise service-layer line coverage to ≥ 70%, focusing on business rules rather than getters.
4. Code quality pass: remove dead code and TODOs, make sure each OOP concept (PRD §9.1) and pattern (§9.2) has a clear Javadoc marker like "OOP: Polymorphism — ..." so you can show it in the viva.
5. Diagrams as code with PlantUML in docs/diagrams/: class diagram (domain + strategy/decorator types), use-case diagram (4 actors), sequence diagram (hold → pay → confirm), ERD (all tables). Render to PNG (PlantUML jar or the IDE plugin).
6. Documentation: README.md (features, stack, setup, profiles, seed users, how to run tests, screenshots), docs/API.md pointing to Swagger UI, ACCEPTANCE.md updated for V2/V3 items, docs/TEST_REPORT.md (test counts, coverage %, concurrency test result).
7. Final seed data for demo: 4 routes, 8 buses (all categories), 6 drivers, schedules for the next 30 days, a few completed trips with feedback, a few bookings in each status.
8. Create a 10-minute demo script (docs/DEMO.md): passenger booking + concurrency proof + cancellation, admin conflict detection + reports, driver status update + tracking.

Done when: a fresh clone builds with ./mvnw verify, the demo script runs end to end on seed data, and all deliverables in PRD §21 exist.
Append "Checkpoint 11 — Phase 10 (Final v3.0)" to CHECKPOINT.md, update the Status Board, commit, and tag v3.0.
```

---

## 🔁 Checkpoint Prompt (end of any phase, if not already done)

```
The current phase is finished. Do the following:
1. Run ./mvnw verify and report the result (tests run, failures, coverage %).
2. Append a new checkpoint entry to CHECKPOINT.md using the exact template in that file:
   phase, date, status, what was built, files/migrations added, tests added, decisions made, known issues / tech debt, and the next step.
3. Update the Status Board table at the top of CHECKPOINT.md.
4. If any decision changed an architecture rule or business rule, update context.md (and the PRD section) and add a row to the Decision Log.
5. Print the git commands to commit and tag this phase (do not run them unless I say so).
```

## ⏯ Resume Prompt (coming back after a break or a new chat)

```
I'm resuming TransitFlow. Read context.md, then CHECKPOINT.md (latest checkpoint and Status Board), then run ./mvnw verify.
Tell me: the last completed phase, whether the build is green, open issues from the last checkpoint, and the exact next step.
Then continue with that next step from PHASE_PROMPTS.md. Do not redo completed work.
```

## 🛠 Fix Prompt (when something breaks)

```
Something is broken in TransitFlow. Read context.md first.
Problem: <paste the error, stack trace, or describe the wrong behaviour>
Steps to reproduce: <steps>
Expected: <what should happen>
1. Find the root cause before changing code and explain it in 2–3 sentences.
2. Fix it with the smallest change that follows context.md rules (no business logic in controllers, BigDecimal for money, Clock for time, Flyway for schema).
3. Add or update a test that fails before the fix and passes after.
4. Run ./mvnw verify.
5. Add a line under "Known issues / fixes" in the latest CHECKPOINT.md entry.
```

## 🎓 Viva Prep Prompt (optional, before submission)

```
Read context.md and scan the codebase. For each OOP concept in PRD §9.1, each pattern in §9.2, and each Java 21 feature in §9.3,
give me: the exact class/method where it is used, a 2-sentence explanation I can say aloud, and one likely examiner question with a short answer.
Also explain how double-booking is prevented, step by step, using the actual code.
```
