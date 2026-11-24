-- TransitFlow Phase 4 Migration: Configurable Fare Rules

CREATE TABLE fare_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    bus_category VARCHAR(30) NOT NULL UNIQUE,
    base_rate_per_km DECIMAL(10, 2) NOT NULL,
    category_multiplier DECIMAL(5, 2) NOT NULL,
    reservation_fee DECIMAL(10, 2) NOT NULL,
    minimum_fare DECIMAL(10, 2) NOT NULL,
    flat_fare_distance_threshold_km DECIMAL(5, 2) NOT NULL DEFAULT 10.00,
    flat_fare_rate DECIMAL(10, 2) NOT NULL DEFAULT 25.00,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at DATETIME NOT NULL
);

INSERT INTO fare_rules (bus_category, base_rate_per_km, category_multiplier, reservation_fee, minimum_fare, flat_fare_distance_threshold_km, flat_fare_rate, active, updated_at)
VALUES
('ORDINARY', 1.50, 1.00, 10.00, 20.00, 10.00, 25.00, TRUE, CURRENT_TIMESTAMP),
('EXPRESS',  1.50, 1.10, 10.00, 20.00, 10.00, 30.00, TRUE, CURRENT_TIMESTAMP),
('AC',       1.50, 1.20, 10.00, 20.00, 10.00, 40.00, TRUE, CURRENT_TIMESTAMP),
('NON_AC',   1.50, 1.00, 10.00, 20.00, 10.00, 25.00, TRUE, CURRENT_TIMESTAMP),
('ELECTRIC', 1.50, 1.15, 10.00, 20.00, 10.00, 35.00, TRUE, CURRENT_TIMESTAMP),
('SLEEPER',  1.50, 1.50, 10.00, 20.00, 10.00, 50.00, TRUE, CURRENT_TIMESTAMP);
