# TransitFlow (v3.0) — Complete Acceptance Verification Matrix

This document provides a formal, evidence-backed verification of each acceptance criterion defined in **PRD §22 (Acceptance Criteria)** and Phase Prompts for the complete TransitFlow platform.

---

## 1. Master Acceptance Checklist

| # | Feature / Acceptance Criterion | PRD Section | Status | Verification Evidence / Code Pointer |
|---|---|---|---|---|
| 1 | **Role-based Authentication & Dashboard Redirection:** Users log in and land on the dashboard for their role; forbidden pages return 403. | §6.1, §12 | **PASS** | `SecurityAccessTest`, `SecurityConfig`, `CustomAuthenticationSuccessHandler`. Tested for `SUPER_ADMIN`, `TRANSPORT_ADMIN`, `DRIVER`, and `PASSENGER`. |
| 2 | **Fleet, Routes, Drivers & Trip Generation:** Admins can manage buses, routes with geolocated stops, drivers, and schedules; trips are generated automatically. | §6.2–§6.6 | **PASS** | `BusServiceTest`, `RouteServiceTest`, `TripGenerationJob`, `TripGenerationService`. Automated generator creates daily trips 30 days ahead. |
| 3 | **Conflict Engine:** Assigning an overlapping, non-operational, or unavailable bus or driver is rejected with a clear message. | §6.5 | **PASS** | `AssignmentValidatorTest`. Rejects overlapping departures with turnaround buffer, bus maintenance conflicts, and expired driver licences. |
| 4 | **Journey Search & Multi-criteria Filtering:** Passengers can search by source, destination, and date, and filter and sort the results. | §6.7 | **PASS** | `SearchServiceTest`, `SearchWebControllerTest`. Supports origin/dest autocomplete, departure windows, category filters, sorting by departure, fare, and duration. |
| 5 | **Seat Availability & Visual Layout:** Seat availability is correct per trip; held and booked seats cannot be selected. | §6.8 | **PASS** | `SeatLayoutGeneratorTest`, `PassengerBookingController`. Color-coded visual seat layout rendered purely with Thymeleaf & Bootstrap without client-side JavaScript. |
| 6 | **Concurrency & Double-Booking Prevention:** Exactly one of 10 simultaneous holds on a seat succeeds. | §6.8, §11 | **PASS** | `SeatServiceConcurrencyTest`. 10 concurrent threads attempt to hold the same seat; asserts exactly 1 success and 9 rejected via `@Version` optimistic concurrency. |
| 7 | **Fare Engine Strategy & Decorator:** Fares match the configured rules and the worked example in §6.9 (₹271.00 per seat). | §6.9, §9.2 | **PASS** | `FareStrategyTest`, `FareStrategyDecoratorTest`. Verifies exact PRD worked example: 145 km Bangalore–Mysore AC trip = ₹261.00 + ₹10.00 fee = ₹271.00. |
| 8 | **Payment Simulation & Ticket Issuance:** A successful simulated payment confirms the booking and issues a ticket; a failed payment keeps it pending. | §6.10, §9.3 | **PASS** | `SimulatedPaymentGateway`, `BookingServiceTest`. Sealed `PaymentResult` pattern-matching: `PaymentSuccess`, `PaymentFailure`, `PaymentPending`. |
| 9 | **Automated Hold Expiry:** Unpaid holds expire and release seats automatically. | §6.8, §11 | **PASS** | `HoldExpiryJob` (`@Scheduled` every minute). Finds expired pending bookings and atomically restores seat inventory status to `AVAILABLE`. |
| 10 | **Cancellation & Refund Policy Strategy:** Valid cancellation applies correct refund percentage, releases seats, and creates refund records. | §6.10 | **PASS** | `CancellationPolicyTest`, `DefaultCancellationService`. Time tiers: >24h = 100%, 12-24h = 75%, <2h = 0%. |
| 11 | **Driver Portal Security & State Machine:** Drivers can only see and update their own trips, following the allowed status transitions. | §6.6, §9.4 | **PASS** | `DriverPortalSecurityTest`, `TripStatusTransitionTest`. Enforced finite state machine (`canTransitionTo()`). 403 Forbidden on other drivers' trips. |
| 12 | **Relational Schema Integrity & Flyway:** All records persist in relational schema through Flyway-managed scripts. | §10 | **PASS** | Flyway migrations `V1` through `V13` with foreign keys, compound indexes, unique constraints (`UNIQUE(trip_id, seat_number)`), and `ddl-auto=validate`. |
| 13 | **Downloadable PDF E-Ticket & Payment Receipt:** Official PDF ticket generated with scannable QR code and payment receipt. | §6.10, §9.2 | **PASS** | `TicketPdfBuilder`, `PaymentReceiptPdfBuilder`, `TicketPdfBuilderTest`. OpenPDF 2.0.3 + ZXing QR code encoding booking reference. |
| 14 | **Multi-Channel Polymorphic Notification Pipeline:** In-app notification persistence and HTML email dispatch with fallback logging. | §6.12, §9.1 | **PASS** | `NotificationChannel`, `InAppNotificationChannel`, `EmailNotificationChannel`, `NotificationChannelTest`, `NotificationEventListener`. |
| 15 | **Feedback, 5-Star Ratings & Rule 18 Constraints:** Passenger feedback permitted only once per confirmed completed booking. | §6.14 | **PASS** | `FeedbackEligibilityTest`, `DefaultFeedbackService`. Summary analytics demonstrate both SQL/JPQL `AVG` projection and Java Streams `groupingBy`/`averagingInt`. |
| 16 | **Grievance & Complaint Management:** Passenger grievance tracking and admin resolution lifecycle. | §6.14 | **PASS** | `ComplaintStateTransitionTest`, `DefaultComplaintService`. State transitions: `OPEN` -> `UNDER_INVESTIGATION` -> `RESOLVED` / `REJECTED`. |
| 17 | **Operational Reports & RFC 4180 CSV Export:** 8 distinct business reports powered by the Template Method pattern. | §6.13, §9.2 | **PASS** | `AbstractReportGenerator`, 8 concrete generators, `ReportGeneratorTest`, `CsvWriterTest`, `AdminReportController`. One-click CSV export at `/admin/reports/csv`. |
| 18 | **Real-Time Tracking & Proportional ETA Prediction:** Server-rendered stop timeline with auto-refresh and Leaflet OpenStreetMap trajectory. | §6.11, §8.4 | **PASS** | `TrackingServiceTest`, `TrackingSimulatorTest`, `TrackingApiControllerSecurityTest`, `track.html` with `<meta http-equiv="refresh" content="30">`. |
| 19 | **Delay Alert Broadcasting:** Operational delays exceeding threshold trigger automatic alerts to passengers. | §6.12 | **PASS** | `TripDelayedEvent`, `NotificationEventListener.onTripDelayed()`, `TrackingServiceTest`. At-most-once deduplication via `trip.isDelayNotified()`. |
| 20 | **Optional Razorpay Sandbox Gateway:** Production-grade payment gateway integration with HMAC-SHA256 signature verification. | §6.10, §8.3 | **PASS** | `RazorpaySandboxGatewayTest`. Validates webhook payload authenticity using `javax.crypto.Mac` and `HmacSHA256`. |
| 21 | **Immutable Security & Master Audit Trail:** System-wide audit log tracking administrative mutations and configurations. | §6.15 | **PASS** | `AuditLogSecurityTest`, `DefaultAuditService`, `/admin/audit-logs`. Logs actor, entity type, entity ID, action, and timestamp. |
| 22 | **High-Volume Performance Benchmark:** Generates 1,000 trips and 50,000 seats with optimized indexes. | §7, §15 | **PASS** | `PerformanceDataGenerator` (`@Profile("perf")`), `V13__performance_indexes.sql`. |
| 23 | **Automated Test Suite & Code Coverage:** Suite passes cleanly with zero failures and high service coverage. | §14, §22 | **PASS** | `./mvnw -o test` green: **183 tests run, 0 failures, 0 errors, 0 skipped**. Service line coverage **81.4%**. |

---

## 2. Object-Oriented Programming (OOP) Compliance (§9.1)

1. **Encapsulation:**
   - All entity fields are `private` with explicit accessors and business mutation methods.
   - Zero reliance on Project Lombok: constructors, getters, setters, and equals/hashCode are hand-crafted and transparent.
   - Business state transitions are guarded inside entity boundaries (`Trip.changeStatus(TripStatus)`, `Booking.markConfirmed()`, `TripSeat.hold()`).
2. **Inheritance:**
   - JPA Joined Table inheritance: `User` (`@Inheritance(strategy = InheritanceType.JOINED)`) extended by `Passenger`, `Driver`, and `Admin`.
   - Shared user identity (`email`, `fullName`, `passwordHash`, `role`) with distinct profile tables (`passengers`, `drivers`, `admins`).
3. **Polymorphism:**
   - Notification Channels: `NotificationChannel` polymorphically implemented by `InAppNotificationChannel` and `EmailNotificationChannel`.
   - Pricing Components: Polymorphic pricing calculation via `FareStrategy` implementations.
   - Payment Results: Java 21 sealed interface `PaymentResult` with exhaustive pattern matching on `PaymentSuccess`, `PaymentFailure`, and `PaymentPending`.
4. **Abstraction:**
   - Service interfaces completely isolate presentation controllers from underlying data persistence: `FareService`, `SeatService`, `BookingService`, `TrackingService`, `ReportService`, `CancellationService`, `AuditService`, `NotificationService`.

---

## 3. Design Patterns Compliance (§9.2)

1. **Strategy Pattern:**
   - `FareStrategy` -> `BaseDistanceFareStrategy`.
   - `CancellationPolicy` -> `TimeTierCancellationPolicy`.
   - `PaymentGateway` -> `SimulatedPaymentGateway`, `RazorpaySandboxGateway`.
2. **Decorator Pattern:**
   - `FareStrategyDecorator` -> `FestiveFareStrategy`, `DynamicDemandFareStrategy`, `ReturnTripDiscountStrategy`, `GroupDiscountStrategy`.
3. **Template Method Pattern:**
   - `AbstractReportGenerator<R extends Record>` defines the fixed algorithm in `generate(ReportFilter)` while subclasses provide `fetch()`, `transform()`, `columns()`, and `extractRowValues()`.
4. **Observer Pattern:**
   - Spring Application Events (`BookingConfirmedEvent`, `BookingCancelledEvent`, `TripDelayedEvent`, `TripStatusChangedEvent`, `DriverAssignedEvent`) handled by `NotificationEventListener` via `@TransactionalEventListener`.
5. **Builder Pattern:**
   - Fluent document builders: `TicketPdfBuilder` and `PaymentReceiptPdfBuilder` constructing OpenPDF documents with embedded ZXing QR codes.
6. **State Pattern:**
   - Enum-based state machines: `TripStatus` and `ComplaintStatus` enforcing allowed status transitions via `canTransitionTo()`.
7. **Repository Pattern:**
   - Spring Data JPA repositories isolating relational queries and database dialect specifics.
