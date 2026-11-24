CREATE TABLE buses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    registration_number VARCHAR(30) NOT NULL,
    category VARCHAR(30) NOT NULL,
    capacity INT NOT NULL,
    seats_per_row INT NOT NULL DEFAULT 4,
    amenities VARCHAR(255),
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_buses_reg UNIQUE (registration_number),
    CONSTRAINT chk_buses_capacity CHECK (capacity > 0)
);

CREATE TABLE bus_maintenance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    bus_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE,
    description VARCHAR(500) NOT NULL,
    cost DECIMAL(10,2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_maintenance_bus FOREIGN KEY (bus_id) REFERENCES buses(id) ON DELETE CASCADE
);

CREATE TABLE routes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(30) NOT NULL,
    source VARCHAR(100) NOT NULL,
    destination VARCHAR(100) NOT NULL,
    distance_km DECIMAL(8,2) NOT NULL,
    est_duration_minutes INT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_routes_code UNIQUE (code)
);

CREATE INDEX idx_routes_source_dest ON routes (source, destination);

CREATE TABLE bus_stops (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    route_id BIGINT NOT NULL,
    stop_name VARCHAR(100) NOT NULL,
    stop_order INT NOT NULL,
    distance_from_source_km DECIMAL(8,2) NOT NULL,
    minutes_from_departure INT NOT NULL,
    latitude DOUBLE,
    longitude DOUBLE,
    CONSTRAINT fk_stops_route FOREIGN KEY (route_id) REFERENCES routes(id) ON DELETE CASCADE,
    CONSTRAINT uk_stops_route_order UNIQUE (route_id, stop_order)
);
