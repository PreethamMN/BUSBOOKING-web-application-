package com.transitflow.service.booking;

import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.Passenger;

import java.util.List;

public interface SeatService {

    Booking holdSeats(Long tripId, List<String> seatNumbers, Passenger passenger);
}
