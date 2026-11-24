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
| 2 | Bus, route, and stop management | ⬜ Not started | — | `phase-2` | — |
| 3 | Drivers, schedules, trips, driver portal | ⬜ Not started | — | `phase-3` | — |
| 4 | Fare engine, search, seat map | ⬜ Not started | — | `phase-4` | — |
| 5 | Booking, holds, simulated payment | ⬜ Not started | — | `phase-5` | — |
| 6 | Cancellation, refunds, dashboard (**MVP**) | ⬜ Not started | — | `v1.0` | — |
| 7 | PDF, notifications, feedback, complaints | ⬜ Not started | — | `phase-7` | — |
| 8 | Reports, audit log, optional Razorpay | ⬜ Not started | — | `v2.0` | — |
| 9 | Simulated tracking, ETA, delays | ⬜ Not started | — | `phase-9` | — |
| 10 | Hardening, docs, diagrams, submission | ⬜ Not started | — | `v3.0` | — |

Legend: ⬜ Not started · 🟨 In progress · ✅ Done · ⛔ Blocked · ⏭ Skipped (with reason)

**Current phase:** Phase 2
**Build status:** PASS (`./mvnw verify` green, 14 tests run, 0 failures)
**Next step:** Run Phase 2 prompt from `PHASE_PROMPTS.md` (Bus, route, and stop management).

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
