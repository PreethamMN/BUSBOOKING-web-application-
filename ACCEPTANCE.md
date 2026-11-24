# TransitFlow MVP (v1.0) — Acceptance Verification Matrix

This document verifies each acceptance criterion specified in **PRD §22 (Acceptance Criteria)** for the TransitFlow MVP release.

---

## Acceptance Criteria Verification Checklist

| # | PRD Acceptance Criterion | Status | Verification Evidence / Method |
|---|---|---|---|
| 1 | **Role-based Authentication & Dashboard Redirection:** Users log in and land on the dashboard for their role; forbidden pages return 403. | **PASS** | Verified by `SecurityAccessTest` (7 tests: passenger, driver, and admin dashboard role redirects; 403 Forbidden assertions on cross-role access) and `CustomAuthenticationSuccessHandler`. |
| 2 | **Fleet, Routes, Drivers & Trip Generation:** Admins can create and manage buses, routes with stops, drivers, and schedules; trips are generated automatically. | **PASS** | Verified by `BusServiceTest`, `RouteServiceTest`, `TripGenerationServiceTest`, and `AdminBusControllerSecurityTest`. Daily & startup generator creates trips 30 days ahead. |
| 3 | **Conflict Engine:** Assigning an overlapping, non-operational, or unavailable bus or driver is rejected with a clear message. | **PASS** | Verified by `AssignmentValidatorTest` (overlap formulas with turnaround buffer, operational bus checks, licence expiry verification). |
| 4 | **Journey Search & Multi-criteria Filtering:** Passengers can search by source, destination, and date, and filter and sort the results. | **PASS** | Verified by `SearchServiceTest` and `SearchWebControllerTest` (case-insensitive city search, departure windows, category filters, sorting by DEPARTURE, FARE, DURATION). |
| 5 | **Seat Availability & Grid Display:** Seat availability is correct per trip; held and booked seats cannot be selected. | **PASS** | Verified by `SearchServiceTest.getTripSeatViews()`, `SeatLayoutGeneratorTest`, and pure Thymeleaf seat map grid rendering (`seat-map.html`). |
| 6 | **Concurrency & Race Condition Prevention:** Exactly one of 10 simultaneous holds on a seat succeeds. | **PASS** | Verified by `BookingConcurrencyTest` (`ExecutorService` + `CountDownLatch` launching 10 concurrent threads on seat 1A; asserts exactly 1 success and 9 `SeatUnavailableException` via `@Version` optimistic concurrency). |
| 7 | **Fare Engine Strategy & Decorator:** Fares match the configured rules and the worked example in §6.9 (₹271.00 per seat). | **PASS** | Verified by `FareEngineTest` (proves exact worked example: 145 km Bangalore–Mysore in AC category = ₹271.00; short-distance flat fares, discounts, and minimum fare guarantee). |
| 8 | **Payment Simulation & Ticket Issuance:** A successful simulated payment confirms the booking and issues a ticket; a failed payment does not. | **PASS** | Verified by `BookingServiceTest` (`testPaymentSuccessConfirmsBooking` creates `Ticket`, marks seats `BOOKED`, and confirms booking; `testPaymentFailureKeepsPending` keeps booking pending). |
| 9 | **Automated Hold Expiry:** Unpaid holds expire and release seats automatically. | **PASS** | Verified by `BookingServiceTest.testHoldExpiryReleasesSeats` and `HoldExpiryJob` (finds expired pending bookings and releases seats back to `AVAILABLE`). |
| 10 | **Cancellation & Refund Policy Strategy:** A valid cancellation applies the correct refund percentage, releases seats, and creates cancellation and refund records. | **PASS** | Verified by `CancellationPolicyTest` (boundary tests at 24h, 2h, <2h), `CancellationServiceTest` (releases seats for immediate re-booking, creates `Cancellation` and `Refund`), and `RefundServiceTest`. |
| 11 | **Driver Portal Security & State Machine:** Drivers can only see and update their own trips, following the allowed status transitions. | **PASS** | Verified by `TripStatusTransitionTest` (parameterized test across all 36 status transition combinations) and `DriverPortalSecurityTest` (403 on other driver trips). |
| 12 | **Database Migration & Schema Integrity:** All records persist in relational schema through Flyway-managed scripts. | **PASS** | Verified by Flyway migrations `V1` through `V10` with foreign keys, unique constraints (`uq_trip_seat`, `uq_booking_reference`, `uq_cancellation_booking`), and `ddl-auto=validate`. |
| 13 | **Object-Oriented Programming & Design Patterns:** Every OOP concept in §9.1 and pattern in §9.2 can be pointed to in the code. | **PASS** | See §OOP Mapping below for explicit code pointers and architectural demonstrations. |
| 14 | **Build & Test Suite:** Build passes cleanly with zero errors. | **PASS** | Verified by `./mvnw test`: 118 tests run, 0 failures, 0 errors. |

---

## OOP & Design Pattern Verification in Codebase

### 1. Object-Oriented Programming Concepts (§9.1)
- **Inheritance:** JPA Joined Table inheritance in `User` -> `Passenger`, `Driver`, `Admin` (`@Inheritance(strategy = InheritanceType.JOINED)`).
- **Polymorphism:** Sealed `FareComponent` implementations (`BaseFare`, `CategoryAdjustment`, `Fee`, `Discount`), sealed `PaymentResult` (`PaymentSuccess`, `PaymentFailure`, `PaymentPending`), and `CancellationPolicy` strategy implementations.
- **Abstraction:** Interface abstractions isolating domain logic: `AuditService`, `AssignmentValidator`, `FareService`, `SeatService`, `BookingService`, `CancellationService`, `RefundService`, `NotificationService`, `DashboardService`.
- **Encapsulation:** Pure Java domain models guarding state transitions with validation: `Trip.changeStatus(TripStatus)`, `Bus.markUnderMaintenance()`, `Booking.confirm()`, `TripSeat.hold()`, `TripSeat.release()`. No Lombok used anywhere.

### 2. Design Patterns (§9.2)
- **Strategy Pattern:**
  - Fare Engine: `FareStrategy` -> `DistanceFareStrategy`, `FlatFareStrategy`.
  - Cancellation Policy: `CancellationPolicy` -> `TimeBasedCancellationPolicy`, `OperatorCancellationPolicy`.
- **Decorator Pattern:**
  - Fare Decorators: `FareStrategyDecorator` -> `ReservationFeeDecorator`, `DiscountDecorator`.
- **Factory Pattern:**
  - `FareStrategyFactory`: dynamically configures base strategies and wraps decorators based on distance and passenger status.
- **State Pattern:**
  - `TripStatus`: Java enum enforcing strict state machine transitions with `canTransitionTo()`.
- **Observer Pattern:**
  - Spring Application Events: `BookingConfirmedEvent`, `BookingCancelledEvent` handled asynchronously by `NotificationEventListener` (`@TransactionalEventListener`).
