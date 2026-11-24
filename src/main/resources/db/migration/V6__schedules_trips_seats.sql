-- TransitFlow Phase 3 Migration: Schedules, Trips, and Trip Seats

CREATE TABLE schedules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    route_id BIGINT NOT NULL,
    default_bus_id BIGINT NOT NULL,
    default_driver_id BIGINT NOT NULL,
    departure_time TIME NOT NULL,
    days_of_week VARCHAR(100) NOT NULL,
    valid_from DATE NOT NULL,
    valid_to DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT fk_schedules_route FOREIGN KEY (route_id) REFERENCES routes(id),
    CONSTRAINT fk_schedules_bus FOREIGN KEY (default_bus_id) REFERENCES buses(id),
    CONSTRAINT fk_schedules_driver FOREIGN KEY (default_driver_id) REFERENCES drivers(user_id)
);

CREATE TABLE trips (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    schedule_id BIGINT NULL,
    route_id BIGINT NOT NULL,
    bus_id BIGINT NOT NULL,
    driver_id BIGINT NOT NULL,
    trip_date DATE NOT NULL,
    departure_at DATETIME NOT NULL,
    arrival_at DATETIME NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT fk_trips_schedule FOREIGN KEY (schedule_id) REFERENCES schedules(id) ON DELETE SET NULL,
    CONSTRAINT fk_trips_route FOREIGN KEY (route_id) REFERENCES routes(id),
    CONSTRAINT fk_trips_bus FOREIGN KEY (bus_id) REFERENCES buses(id),
    CONSTRAINT fk_trips_driver FOREIGN KEY (driver_id) REFERENCES drivers(user_id),
    CONSTRAINT uq_schedule_trip UNIQUE (schedule_id, trip_date)
);

CREATE INDEX idx_trips_date_route ON trips(trip_date, route_id);
CREATE INDEX idx_trips_driver ON trips(driver_id, departure_at);
CREATE INDEX idx_trips_bus ON trips(bus_id, departure_at);

CREATE TABLE trip_seats (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    trip_id BIGINT NOT NULL,
    seat_number VARCHAR(10) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    held_until DATETIME NULL,
    booking_id BIGINT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_trip_seats_trip FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE,
    CONSTRAINT uq_trip_seat UNIQUE (trip_id, seat_number)
);

CREATE INDEX idx_trip_seats_trip ON trip_seats(trip_id);
CREATE INDEX idx_trip_seats_held ON trip_seats(held_until);
CREATE INDEX idx_trip_seats_status ON trip_seats(trip_id, status);
