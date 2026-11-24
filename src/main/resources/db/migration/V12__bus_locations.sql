-- TransitFlow Phase 9 Migration: Live Bus Location Tracking and Delay Notification Flag
CREATE TABLE bus_locations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    trip_id BIGINT NOT NULL,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    speed_kmh DOUBLE,
    last_stop_order INT,
    recorded_at DATETIME NOT NULL,
    CONSTRAINT fk_bus_locations_trip FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
);

CREATE INDEX idx_bus_locations_trip_time ON bus_locations(trip_id, recorded_at DESC);

ALTER TABLE trips ADD COLUMN delay_notified BOOLEAN NOT NULL DEFAULT FALSE;
