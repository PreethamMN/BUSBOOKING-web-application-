-- TransitFlow Phase 10 Migration: Performance & Query Optimization Indexes per PRD §7
CREATE INDEX IF NOT EXISTS idx_trip_seats_trip_status ON trip_seats (trip_id, status);
CREATE INDEX IF NOT EXISTS idx_bookings_passenger_created ON bookings (passenger_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_trips_date_status_dep ON trips (trip_date, status, departure_at);
CREATE INDEX IF NOT EXISTS idx_payments_booking_status ON payments (booking_id, status);
