# TransitFlow — Public Transportation & Bus Booking Management System

TransitFlow is a full-stack public bus transit and ticket booking web application built with **Java 21** and **Spring Boot 3.4.3**. It provides server-rendered **Thymeleaf** portals for passengers, drivers, and transport administrators alongside a **REST API** documented with OpenAPI/Swagger, **Flyway**-managed database migrations, **OpenPDF + ZXing** QR e-tickets, and **Docker Compose** support.

---

## Features

### Passenger Portal
- **Trip Search & Seat Selection:** Search scheduled trips by origin, destination, and date, inspect route stops, bus categories, and real-time seat availability.
- **Concurrency-Safe Seat Holds:** Places a 10-minute temporary hold on up to 6 seats per booking (`@Version` optimistic locking on `trip_seats` to prevent double-booking).
- **Checkout & E-Tickets:** Simulated payment workflow with itemized fare breakdown, booking confirmation (`TF-XXXXXX`), and downloadable **PDF e-tickets with embedded ZXing QR codes** and payment receipts.
- **Self-Service Management:** View upcoming/past bookings, preview cancellation refund tiers and cancel bookings, submit trip feedback & complaints, and view in-app notifications.

### Driver Portal
- **Duty Dashboard & Manifest:** View assigned trips, vehicle details, and confirmed passenger manifests.
- **Trip Lifecycle Management:** Advance trip statuses (`BOARDING`, `DEPARTED`, `COMPLETED`) with enforced state transitions.
- **Live GPS Telemetry:** Submit live location updates and track route progress, ETA, and delay alerts (includes a configurable tracking simulator).

### Admin Portal
- **Operations & Fleet Management:** Manage buses, routes with geolocated stops, recurring schedules (with 30-day trip generation and 30-minute turnaround buffers), fare rules, and cancellation rules.
- **Governance & Support:** Review bookings, audit logs, passenger feedback, complaints, and publish announcements.
- **Operational Reports:** Generate and export operational reports (including RFC 4180 CSV export).

### REST API
- Stateless HTTP Basic-secured REST endpoints under `/api/**` (`/api/auth`, `/api/buses`, `/api/routes`, `/api/trips`, `/api/bookings`, `/api/driver`, `/api/tracking`) with **RFC 9457 Problem Details** error responses and interactive **Swagger UI**.

---

## Tech Stack

| Layer | Technology |
|---|---|
| **Language & Runtime** | Java 21 LTS (Virtual Threads enabled) |
| **Framework** | Spring Boot 3.4.3 (Web, Actuator, Thymeleaf, Validation, Mail) |
| **Security** | Spring Security 6 (Form Login + CSRF for Web; Stateless HTTP Basic for `/api/**`) |
| **UI** | Thymeleaf, Bootstrap 5.3.3 (WebJars) |
| **Persistence & Migrations** | Spring Data JPA, Hibernate, Flyway (`V1`–`V13`) |
| **Databases** | H2 (MySQL compatibility mode, default local DB) / MySQL 8.0 |
| **Documents & QR** | OpenPDF 2.0.3, ZXing 3.5.3 |
| **API Docs** | springdoc-openapi 2.8.5 (Swagger UI) |
| **Testing & Coverage** | JUnit 5, Spring Security Test, Testcontainers (MySQL), JaCoCo 0.8.12 |
| **Containers** | Docker (multi-stage Eclipse Temurin 21 Alpine) & Docker Compose |

---

## Project Structure

```text
.
├── Dockerfile
├── docker-compose.yml
├── pom.xml
├── mvnw / mvnw.cmd
├── docs/
│   ├── API.md                  # REST API & RFC 9457 error reference
│   ├── DEMO.md                 # End-to-end demonstration walkthrough
│   ├── TEST_REPORT.md          # Automated test & concurrency verification report
│   └── diagrams/               # PlantUML architecture diagrams (ERD, Class, Sequence, Use Case)
└── src/
    ├── main/
    │   ├── java/com/transitflow/
    │   │   ├── api/            # REST API controllers (/api/**)
    │   │   ├── config/         # Security, properties, dev data seeder, tracking/clock config
    │   │   ├── domain/         # JPA entities, enums, converters
    │   │   ├── dto/            # Request/response DTOs and form models
    │   │   ├── repository/     # Spring Data JPA repositories
    │   │   ├── service/        # Booking, fare, PDF, notification, tracking, reporting services
    │   │   ├── util/           # City search matcher, CSV writer, reference generators
    │   │   └── web/            # Thymeleaf MVC controllers
    │   └── resources/
    │       ├── application.yml
    │       ├── db/migration/   # Flyway SQL migrations (V1–V13)
    │       └── templates/      # Thymeleaf HTML views (passenger, driver, admin)
    └── test/                   # Unit, integration, security, and regression tests
```

---

## Getting Started

### Option 1: Run Locally with Maven Wrapper (Default H2 File Database)

**Prerequisites:** Java 21 JDK

```bash
# Linux / macOS
./mvnw spring-boot:run

# Windows (PowerShell / CMD)
.\mvnw.cmd spring-boot:run
```

By default (`application.yml`), the app starts on `http://localhost:8080` using a local H2 database in MySQL mode (`./target/transitflow_db`), runs Flyway migrations automatically, and seeds sample routes, buses, schedules, and users via `DevDataSeeder`.

### Option 2: Run with Docker Compose (MySQL 8.0 + App)

**Prerequisites:** Docker & Docker Compose

```bash
docker compose up --build
```

This starts:
- **MySQL 8.0** (`transitflow-mysql`) on port `3306` (`transitflow_db`)
- **TransitFlow App** (`transitflow-app`) on port `8080`

### Option 3: Connect to an External MySQL Instance

Override datasource environment variables when starting the application:

```bash
SPRING_DATASOURCE_URL="jdbc:mysql://localhost:3306/transitflow_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata" \
SPRING_DATASOURCE_DRIVER_CLASS_NAME="com.mysql.cj.jdbc.Driver" \
SPRING_DATASOURCE_USERNAME="transitflow" \
SPRING_DATASOURCE_PASSWORD="your_password" \
./mvnw spring-boot:run
```

---

## Useful URLs

- **Web Application:** `http://localhost:8080/`
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON Spec:** `http://localhost:8080/v3/api-docs`
- **Health Check (Actuator):** `http://localhost:8080/actuator/health`

---

## Default Seeded Demo Accounts

When running with the `default` or `dev` Spring profile (`DevDataSeeder`), the following accounts are seeded automatically:

| Role | Email | Password |
|---|---|---|
| **Super Admin** | `super@transitflow.dev` | `Admin@123` |
| **Transport Admin** | `admin@transitflow.dev` | `Admin@123` |
| **Driver** | `driver1@transitflow.dev` (through `driver10@transitflow.dev`) | `Driver@123` |
| **Passenger** | `passenger1@transitflow.dev` (through `passenger4@transitflow.dev`) | `Pass@123` |

---

## Running Tests

```bash
# Run full test suite
./mvnw test

# Run tests and generate JaCoCo coverage report
./mvnw verify
```

---

## Documentation

- [REST API Reference](docs/API.md)
- [Demo Walkthrough](docs/DEMO.md)
- [Test Report](docs/TEST_REPORT.md)
- [Architecture & UML Diagrams](docs/diagrams/)
