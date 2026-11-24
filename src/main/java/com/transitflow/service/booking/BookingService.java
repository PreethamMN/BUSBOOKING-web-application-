package com.transitflow.service.booking;

import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.Passenger;
import com.transitflow.domain.model.Payment;
import com.transitflow.domain.model.Ticket;
import com.transitflow.dto.PaymentForm;
import com.transitflow.service.payment.PaymentResult;

import java.util.List;

public interface BookingService {

    PaymentResult pay(String reference, PaymentForm form, Passenger passenger);

    Booking getRequiredBooking(String reference);

    Booking getRequiredBookingForPassenger(String reference, Long passengerId);

    List<Booking> listBookingsForPassenger(Long passengerId);

    Ticket getTicket(String reference);

    List<Payment> listPayments(Long bookingId);
}
