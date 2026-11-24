# TransitFlow — Public Transportation Management System

TransitFlow is a centralized public bus transportation management application and Java OOP academic project designed to simplify bus operations and passenger ticketing.

## Technology Stack

- **Language:** Java 21 LTS
- **Framework:** Spring Boot 3.4.3
- **Web/UI:** Spring MVC, Thymeleaf, Bootstrap 5 (WebJars), no JavaScript required for core flows
- **Security:** Spring Security, Session Form Login, BCrypt, Role-Based Access Control
- **Database & Persistence:** MySQL 8, Flyway database migrations, Spring Data JPA, Hibernate (`ddl-auto=validate`)
- **Testing:** JUnit 5, Mockito, AssertJ, MockMvc, H2 (test profile), Testcontainers MySQL (it profile), JaCoCo code coverage

## Project Architecture

```
Browser → Controller (web/ or api/) → Service → Repository → Database (MySQL)
```

- **Web Controllers:** Render Thymeleaf views with Bootstrap styling.
- **API Controllers:** REST endpoints providing RFC 9457 `ProblemDetail` errors.
- **Service Layer:** Transactional business logic boundaries; protects state invariants.
- **Domain Layer:** Encapsulated entities, records for immutable DTOs, domain enums.
- **Flyway Migrations:** All schema changes managed via versioned SQL scripts (`db/migration`).

## Prerequisites

- Java 21+ JDK
- Git
- MySQL 8.0+ (for `dev` profile)

## Quick Start

### 1. Run with local MySQL (`dev` profile)
```bash
# Ensure MySQL is running on localhost:3306 with database transitflow_dev
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```
Access the application at `http://localhost:8080/`.

### 2. Run unit and slice tests (`test` profile with in-memory H2)
```bash
./mvnw test
```

### 3. Run full verification and JaCoCo coverage
```bash
./mvnw verify
```
The JaCoCo coverage report will be generated at `target/site/jacoco/index.html`.

## Profiles

- `dev`: Local MySQL database (`transitflow_dev`), Flyway migrations, development configurations.
- `test`: Fast in-memory H2 database in MySQL compatibility mode for unit and slice tests.
- `it`: Testcontainers MySQL integration test suite.

## Seed Accounts (from Phase 1)

| Role | Email | Password |
|---|---|---|
| SUPER_ADMIN | `super@transitflow.dev` | `Admin@123` |
| TRANSPORT_ADMIN | `admin@transitflow.dev` | `Admin@123` |
| DRIVER | `driver1@transitflow.dev` | `Driver@123` |
| PASSENGER | `passenger1@transitflow.dev` | `Pass@123` |
