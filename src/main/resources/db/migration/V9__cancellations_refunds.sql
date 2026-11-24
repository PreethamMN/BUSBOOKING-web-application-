-- =========================================================================
-- TransitFlow V9: Cancellation Rules, Cancellations, and Refunds Schema
-- =========================================================================

CREATE TABLE cancellation_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    min_hours_before_departure INT NOT NULL,
    max_hours_before_departure INT NULL,
    refund_percentage DECIMAL(5, 2) NOT NULL,
    description VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE cancellations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL UNIQUE,
    actor_id BIGINT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    total_amount DECIMAL(10, 2) NOT NULL,
    refund_amount DECIMAL(10, 2) NOT NULL,
    charge_amount DECIMAL(10, 2) NOT NULL,
    cancelled_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cancellation_booking FOREIGN KEY (booking_id) REFERENCES bookings(id),
    CONSTRAINT fk_cancellation_actor FOREIGN KEY (actor_id) REFERENCES users(id)
);

CREATE TABLE refunds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    cancellation_id BIGINT NOT NULL,
    booking_id BIGINT NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    gateway_reference VARCHAR(100) NULL,
    processed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_refund_cancellation FOREIGN KEY (cancellation_id) REFERENCES cancellations(id),
    CONSTRAINT fk_refund_booking FOREIGN KEY (booking_id) REFERENCES bookings(id)
);

CREATE INDEX idx_refund_status ON refunds(status);
CREATE INDEX idx_cancellation_actor ON cancellations(actor_id);

-- Seed default cancellation policy bands per PRD §6.10
INSERT INTO cancellation_rules (min_hours_before_departure, max_hours_before_departure, refund_percentage, description, active)
VALUES
(24, NULL, 90.00, '24 hours or more before departure: 90% refund', TRUE),
(2, 24, 50.00, 'Between 2 and 24 hours before departure: 50% refund', TRUE),
(0, 2, 0.00, 'Less than 2 hours before departure: No refund allowed', TRUE);
