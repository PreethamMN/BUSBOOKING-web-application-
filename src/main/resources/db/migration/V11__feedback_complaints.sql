-- V11: Feedback, Ratings, Complaints, and Booking Reminder Tracking
-- Per PRD §6.12, §6.14, and Rule 18

ALTER TABLE bookings ADD COLUMN reminder_sent BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE feedbacks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    passenger_id BIGINT NOT NULL,
    route_id BIGINT NOT NULL,
    bus_id BIGINT NOT NULL,
    rating INT NOT NULL,
    comment TEXT,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT uq_feedback_booking UNIQUE (booking_id),
    CONSTRAINT fk_feedback_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE,
    CONSTRAINT fk_feedback_passenger FOREIGN KEY (passenger_id) REFERENCES passengers(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_feedback_route FOREIGN KEY (route_id) REFERENCES routes(id) ON DELETE CASCADE,
    CONSTRAINT fk_feedback_bus FOREIGN KEY (bus_id) REFERENCES buses(id) ON DELETE CASCADE
);

CREATE INDEX idx_feedback_route ON feedbacks(route_id);
CREATE INDEX idx_feedback_bus ON feedbacks(bus_id);

CREATE TABLE complaints (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    passenger_id BIGINT NOT NULL,
    booking_id BIGINT,
    category VARCHAR(50) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_complaint_passenger FOREIGN KEY (passenger_id) REFERENCES passengers(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_complaint_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE SET NULL
);

CREATE INDEX idx_complaint_passenger ON complaints(passenger_id);
CREATE INDEX idx_complaint_status ON complaints(status);

CREATE TABLE complaint_responses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    complaint_id BIGINT NOT NULL,
    responder_id BIGINT NOT NULL,
    responder_role VARCHAR(50) NOT NULL,
    message TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_response_complaint FOREIGN KEY (complaint_id) REFERENCES complaints(id) ON DELETE CASCADE,
    CONSTRAINT fk_response_responder FOREIGN KEY (responder_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_complaint_response ON complaint_responses(complaint_id);
