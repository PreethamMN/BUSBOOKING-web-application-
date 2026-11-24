# TransitFlow — Public Transportation Management System

[![Java Version](https://img.shields.io/badge/Java-21%20LTS-orange.svg)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.3-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Build Status](https://img.shields.io/badge/Build-PASSING%20(183%20tests)-success.svg)](docs/TEST_REPORT.md)
[![Zero JS](https://img.shields.io/badge/Core%20MVP-Zero%20JavaScript-blue.svg)](TransitFlow_PRD.md)
[![License](https://img.shields.io/badge/License-Academic%20Project-lightgrey.svg)](LICENSE)

TransitFlow is a modern, enterprise-grade public bus transportation management platform developed purely in **Java 21 LTS** and **Spring Boot 3.4.3**. Built following rigorous academic object-oriented constraints, the system deliberately eschews Project Lombok in order to make pure object-oriented encapsulation, inheritance, polymorphism, and design patterns fully visible and inspectable.

---

## Architecture & Technology Stack

```
   Browser (Thymeleaf / HTML5 / Bootstrap 5 / Zero JS)
                           │
                           ▼
          Spring Security (Session Form Login & RBAC)
                           │
          ┌────────────────┴────────────────┐
          ▼                                 ▼
   Web Controllers                   REST Controllers
   (Spring MVC + Thymeleaf)          (OpenAPI / RFC 9457)
          │                                 │
          └────────────────┬────────────────┘
                           ▼
               Service Layer Boundaries
       (Transactions, Clock, Pricing Strategy, Holds)
                           │
          ┌────────────────┴────────────────┐
          ▼                                 ▼
   Spring Data JPA & Hibernate      Domain Events (Observer)
   (ddl-auto=validate)              (In-App & Email Channels)
          │                                 │
          ▼                                 ▼
   Flyway Versioned Migrations       OpenPDF + ZXing QR Engine
   (MySQL 8 / H2 MySQL Mode)         (Downloadable E-Tickets)
```

- **Backend:** Java 21 LTS, Spring Boot 3.4.3, Spring Data JPA, Hibernate 6.6, Spring Security 6.4.
- **Frontend / Templating:** Thymeleaf 3.1, Bootstrap 5.3.3 (WebJars), Bootstrap Icons, OpenStreetMap / Leaflet (isolated enhancement). **Zero client-side JavaScript required for core flows.**
- **Database & Migration:** MySQL 8.0, Flyway Database Migrations (`V1` through `V13`), In-memory H2 (for fast offline test suites).
- **Document & QR Generation:** OpenPDF 2.0.3, ZXing Core 3.5.3 (encodes dynamic booking references into vector/raster QR codes).
- **Testing:** JUnit 5 Jupiter, Mockito 5.14, AssertJ, Spring MockMvc, JaCoCo Coverage.

---

## Key Features & Functional Modules

### 1. Passenger Experience
- **Journey Search:** Search by origin, destination, and travel date with multi-criteria filters (AC, Sleeper, Express, Ordinary, Electric) and sorting (fare, departure, duration).
- **Interactive Seat Map:** Visual, color-coded seat inventory layout (Available, Held, Booked).
- **Atomic 10-Minute Seat Holds:** Concurrency-safe seat reservation powered by JPA `@Version` optimistic locking and database constraints (`UNIQUE(trip_id, seat_number)`). Prevents double-booking under race conditions.
- **Dynamic Pricing Engine:** Strategy & Decorator pattern fare calculation (base distance + bus category multiplier + dynamic demand/festive adjustments).
- **Downloadable Documents:** High-resolution official E-Ticket PDF with embedded ZXing QR code and itemized Payment Receipt PDF.
- **Self-Service Cancellations:** Tiered refund policy engine (>24h = 100%, 12-24h = 75%, <2h = 0%).
- **Live Vehicle Tracking:** Real-time bus trajectory and stop progress timeline with auto-refresh (`<meta http-equiv="refresh" content="30">`) and progressive Leaflet/OpenStreetMap route view.
- **Grievance Portal:** File complaints with category tracking (`CLEANLINESS`, `DRIVER_BEHAVIOUR`, `DELAY`, `AC_FAILURE`) and view administrative resolution notes.
- **5-Star Trip Ratings:** Rule 18 enforced feedback system (only completed trips, confirmed bookings, once per journey).

### 2. Driver Duty Portal
- **Duty Roster:** View assigned daily trips, vehicle details, departure times, and passenger manifests.
- **Trip Lifecycle Console:** Strict finite state machine transitions (`SCHEDULED` → `BOARDING` → `DEPARTED` → `COMPLETED`).
- **Telemetry Ingestion:** Transmit live GPS coordinates, vehicle speed, and last passed stop order (`POST /api/tracking/location`).

### 3. Transport Operations Administration
- **Fleet Management:** Register buses, seat configurations (2+2, 2+1), amenities, and scheduled maintenance records.
- **Route & Stop Master:** Define transit corridors, distances, durations, and intermediate stops with geographic coordinates.
- **Schedule Engine:** Define recurring service templates (e.g. daily, weekdays) automatically generating scheduled trips 30 days in advance.
- **Announcement Broadcast:** Dispatch priority travel advisories and alerts to passengers and drivers.
- **Grievance Resolution:** Review, investigate, and resolve passenger complaints.

### 4. Super Administrator Governance
- **Role-Based Access Control:** Manage system administrators, drivers, and passenger accounts with automatic lockout after 5 consecutive failed attempts.
- **Pricing & Policy Configuration:** Configure fare rules, multipliers, and cancellation refund percentages dynamically.
- **Operational Analytics & Reports:** 8 distinct business reports powered by the Template Method pattern with one-click RFC 4180 CSV export.
- **Immutable Security Audit Trail:** System-wide audit log tracking administrative mutations and configurations.

---

## Object-Oriented Design Patterns

| Pattern | Implementation Class | Academic Purpose & Viva Defense |
|---|---|---|
| **Strategy** | `FareStrategy`, `CancellationPolicy`, `PaymentGateway` | Encapsulates swappable pricing formulas, refund policies, and simulated vs Razorpay payment processing without mutating service logic. |
| **Decorator** | `FareStrategyDecorator` (`FestiveFareStrategy`, `DynamicDemandFareStrategy`, `ReturnTripDiscountStrategy`) | Dynamically stacks promotional multipliers, holiday pricing, and return discounts onto base distance fares without subclass explosion. |
| **Observer** | `NotificationEventListener` (`@TransactionalEventListener`) | Decouples business transactions from multi-channel notifications (in-app alerts, HTML emails) via Spring Application Events. |
| **Template Method** | `AbstractReportGenerator<R extends Record>` | Defines the fixed report execution algorithm (`generate()` calls `fetch()`, `transform()`, `columns()`, `extractRowValues()`, `renderCsv()`) while subclasses provide data queries. |
| **Builder** | `TicketPdfBuilder`, `PaymentReceiptPdfBuilder` | Step-by-step fluent document assembly constructing OpenPDF layouts, tables, and ZXing QR code matrices. |
| **State** | `TripStatus`, `ComplaintStatus` | Enum-based state machines enforcing allowed lifecycle transitions via `canTransitionTo()` and throwing custom domain exceptions on illegal transitions. |
| **Repository** | `BookingRepository`, `TripRepository`, etc. | Decouples business domain models from database queries and persistence dialect specifics. |

---

## Default Assessment & Demo Accounts

| Role | Email Address | Password | Permissions & Dashboard |
|---|---|---|---|
| **Super Admin** | `super@transitflow.dev` | `Admin@123` | Full system access, audit logs, user management (`/admin/dashboard`) |
| **Transport Admin** | `admin@transitflow.dev` | `Admin@123` | Fleet, routes, schedules, reports, complaints (`/admin/dashboard`) |
| **Driver** | `driver1@transitflow.dev` | `Driver@123` | Assigned trips, status updates, manifest (`/driver/dashboard`) |
| **Passenger 1** | `passenger1@transitflow.dev` | `Pass@123` | Ticket booking, history, tracking, feedback (`/passenger/dashboard`) |
| **Passenger 2** | `passenger2@transitflow.dev` | `Pass@123` | Used for concurrency and race condition demonstration |

---

## Quick Start & Running the Project

### Prerequisites
- **Java 21+ LTS** (`java -version`)
- **Maven 3.9+** (or use included `./mvnw.cmd`)
- **MySQL 8.0+** (optional; in-memory H2 used automatically for tests)

### 1. Run Application (Development Mode)
```bash
# Runs with local MySQL (ensure database transitflow_dev exists) or default settings
./mvnw spring-boot:run
```
Access the application at [http://localhost:8080/](http://localhost:8080/).

### 2. Run Test Suite (Fast Offline H2 Mode)
```bash
./mvnw -o test
```
Executes all **183 unit, integration, and security tests** in ~30 seconds with 0 failures.

### 3. High-Volume Performance Benchmark Mode
```bash
# Populates 1,000 trips and 50,000 trip seats to test NFR query performance
./mvnw spring-boot:run -Dspring-boot.run.profiles=perf
```

---

## Documentation Index

- [Interactive API Specification (docs/API.md)](docs/API.md)
- [10-Minute Viva Demonstration Script (docs/DEMO.md)](docs/DEMO.md)
- [Automated Test & Verification Report (docs/TEST_REPORT.md)](docs/TEST_REPORT.md)
- [PRD Acceptance Verification Matrix (ACCEPTANCE.md)](ACCEPTANCE.md)
- [Project Checkpoint & Change Log (CHECKPOINT.md)](CHECKPOINT.md)
- [PlantUML Architecture Diagrams (docs/diagrams/)](docs/diagrams/)
  - [Class Diagram](docs/diagrams/class_diagram.puml)
  - [Use Case Diagram](docs/diagrams/use_case_diagram.puml)
  - [Sequence Diagram](docs/diagrams/sequence_diagram.puml)
  - [Entity Relationship Diagram](docs/diagrams/erd.puml)
