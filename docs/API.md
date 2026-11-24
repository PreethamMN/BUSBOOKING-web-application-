# TransitFlow — REST API Reference & Swagger Specification

TransitFlow exposes a comprehensive RESTful API alongside its server-rendered Thymeleaf web application per PRD §8 and §17.

## Interactive API Documentation

When the application is running, the interactive OpenAPI 3.0 Swagger UI is accessible at:
- **Swagger UI:** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **OpenAPI JSON Spec:** [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

---

## Error Handling Standard (RFC 9457)

All REST API endpoints return structured errors according to the **RFC 9457 Problem Details for HTTP APIs** specification:

```json
{
  "type": "https://transitflow.dev/errors/bad-request",
  "title": "Validation Failed",
  "status": 400,
  "detail": "Latitude must be between -90.0 and 90.0",
  "instance": "/api/tracking/location"
}
```

Standard Status Codes:
- `400 Bad Request`: Validation failure, invalid coordinates, or invalid parameters.
- `401 Unauthorized`: Missing or invalid session/credentials.
- `403 Forbidden`: Insufficient RBAC permissions (e.g. non-driver calling telemetry ingest).
- `404 Not Found`: Entity (trip, booking, route, bus) does not exist.
- `409 Conflict`: Concurrency conflict (optimistic lock failure, seat held by another user).
- `422 Unprocessable Entity`: Business rule failure (past departure date, refund rule violated).

---

## Endpoint Catalog

### 1. Authentication (`/api/auth`)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Registers a new passenger account |
| `POST` | `/api/auth/login` | Public | Authenticates credentials and returns user profile |

---

### 2. Fleet & Bus Inventory (`/api/buses`)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/buses` | Public / Auth | Lists all buses in the fleet |
| `GET` | `/api/buses/{id}` | Public / Auth | Retrieves specific bus specifications and amenities |
| `POST` | `/api/buses` | `SUPER_ADMIN`, `TRANSPORT_ADMIN` | Registers a new bus into inventory |

---

### 3. Routes & Stops (`/api/routes`)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/routes` | Public | Lists all active transport corridors |
| `GET` | `/api/routes/{id}` | Public | Retrieves route details and ordered geolocated stops |
| `POST` | `/api/routes` | `SUPER_ADMIN`, `TRANSPORT_ADMIN` | Configures a new route with stop coordinates |

---

### 4. Trip Search & Schedules (`/api/trips`)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/trips` | Public | Lists scheduled trips |
| `GET` | `/api/trips/{id}` | Public | Retrieves trip details, assigned driver, bus, and seat availability |
| `GET` | `/api/trips/search` | Public | Searches available candidate trips by origin, destination, and travel date |

---

### 5. Seat Booking & Hold Lifecycle (`/api/bookings`)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/bookings/hold` | `PASSENGER` | Places a temporary 10-minute hold on selected seats via optimistic locking (`@Version`) |
| `POST` | `/api/bookings/{ref}/confirm` | `PASSENGER` | Confirms booking and processes payment (idempotent charge) |
| `GET` | `/api/bookings/{ref}` | `PASSENGER` (Owner) | Retrieves booking details, payment receipt, and e-ticket number |

---

### 6. Driver Portal & Duty Operations (`/api/driver`)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/driver/trips` | `DRIVER` | Retrieves assigned duty trips for the authenticated driver |
| `POST` | `/api/driver/trips/{id}/status` | `DRIVER` (Assigned) | Advances trip lifecycle status (`BOARDING`, `DEPARTED`, `COMPLETED`) |

---

### 7. Real-Time Telemetry & Tracking (`/api/tracking`)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/tracking/location` | `DRIVER` (Assigned) | Ingests real-time GPS telemetry point (lat, long, speed, last stop order) |
| `GET` | `/api/tracking/trips/{tripId}` | Public | Retrieves real-time vehicle coordinates, ETA projections, and stop timeline progress |

#### Sample Telemetry Payload:
```json
{
  "tripId": 100,
  "latitude": 12.7984,
  "longitude": 77.3824,
  "speedKmh": 52.4,
  "lastStopOrder": 2
}
```

#### Sample Tracking Response:
```json
{
  "tripId": 100,
  "routeCode": "BLR-MYS-01",
  "routeName": "Bengaluru to Mysuru",
  "source": "Bengaluru",
  "destination": "Mysuru",
  "busRegistration": "KA-01-F-1001",
  "busCategory": "AC",
  "driverName": "Ramesh Kumar",
  "status": "DEPARTED",
  "scheduledDeparture": "2026-06-01T10:00:00",
  "scheduledArrival": "2026-06-01T13:00:00",
  "estimatedArrival": "2026-06-01T13:15:00",
  "delayMinutes": 15,
  "currentLatitude": 12.7984,
  "currentLongitude": 77.3824,
  "currentSpeedKmh": 52.4,
  "lastStopOrder": 2,
  "lastRecordedAt": "2026-06-01T11:15:30",
  "stops": [
    {
      "stopOrder": 1,
      "stopName": "Bengaluru Majestic",
      "distanceFromSourceKm": 0.0,
      "minutesFromDeparture": 0,
      "scheduledArrival": "2026-06-01T10:00:00",
      "estimatedArrival": "2026-06-01T10:00:00",
      "state": "PASSED",
      "latitude": 12.9716,
      "longitude": 77.5946,
      "delayMinutes": 0
    },
    {
      "stopOrder": 2,
      "stopName": "Bidadi Industrial Hub",
      "distanceFromSourceKm": 32.0,
      "minutesFromDeparture": 40,
      "scheduledArrival": "2026-06-01T10:40:00",
      "estimatedArrival": "2026-06-01T10:55:00",
      "state": "CURRENT",
      "latitude": 12.7984,
      "longitude": 77.3824,
      "delayMinutes": 15
    }
  ]
}
```
