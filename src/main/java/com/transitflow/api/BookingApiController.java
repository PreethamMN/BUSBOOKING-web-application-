package com.transitflow.api;

import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.Passenger;
import com.transitflow.domain.model.Ticket;
import com.transitflow.dto.BookingResponse;
import com.transitflow.dto.HoldSeatsRequest;
import com.transitflow.dto.PaymentForm;
import com.transitflow.dto.PaymentResponse;
import com.transitflow.exception.ValidationException;
import com.transitflow.repository.PassengerRepository;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.booking.BookingService;
import com.transitflow.service.booking.SeatService;
import com.transitflow.service.payment.PaymentResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Bookings", description = "Passenger Seat Hold, Payment and Reservation APIs")
public class BookingApiController {

    private final SeatService seatService;
    private final BookingService bookingService;
    private final CurrentUserService currentUserService;
    private final PassengerRepository passengerRepository;

    public BookingApiController(SeatService seatService,
                                BookingService bookingService,
                                CurrentUserService currentUserService,
                                PassengerRepository passengerRepository) {
        this.seatService = seatService;
        this.bookingService = bookingService;
        this.currentUserService = currentUserService;
        this.passengerRepository = passengerRepository;
    }

    private Passenger getRequiredPassenger() {
        Long userId = currentUserService.getRequiredCurrentUserId();
        return passengerRepository.findById(userId)
                .orElseThrow(() -> new ValidationException("Authenticated user is not a Passenger"));
    }

    @PostMapping
    @PreAuthorize("hasRole('PASSENGER')")
    @Operation(summary = "Hold seats for 10 minutes")
    public ResponseEntity<BookingResponse> holdSeats(@Valid @RequestBody HoldSeatsRequest request) {
        Passenger passenger = getRequiredPassenger();
        Booking booking = seatService.holdSeats(request.tripId(), request.seatNumbers(), passenger);
        return ResponseEntity.status(HttpStatus.CREATED).body(BookingResponse.from(booking));
    }

    @PostMapping("/{ref}/payments")
    @PreAuthorize("hasRole('PASSENGER')")
    @Operation(summary = "Process payment for a held booking")
    public ResponseEntity<PaymentResponse> pay(@PathVariable String ref,
                                               @Valid @RequestBody PaymentForm form) {
        Passenger passenger = getRequiredPassenger();
        PaymentResult result = bookingService.pay(ref, form, passenger);

        return switch (result) {
            case PaymentResult.PaymentSuccess s -> {
                Ticket ticket = bookingService.getTicket(ref);
                yield ResponseEntity.ok(new PaymentResponse("SUCCESS", s.reference(), s.amount(), ticket.getTicketNumber(), "Payment successful"));
            }
            case PaymentResult.PaymentFailure f -> {
                yield ResponseEntity.badRequest().body(new PaymentResponse("FAILED", null, null, null, f.reason()));
            }
            case PaymentResult.PaymentPending p -> {
                yield ResponseEntity.status(HttpStatus.ACCEPTED).body(new PaymentResponse("PENDING", p.reference(), null, null, "Payment is pending"));
            }
        };
    }

    @GetMapping("/{ref}")
    @PreAuthorize("hasAnyRole('PASSENGER', 'TRANSPORT_ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Get booking by reference")
    public ResponseEntity<BookingResponse> getBooking(@PathVariable String ref) {
        Long userId = currentUserService.getRequiredCurrentUserId();
        boolean isAdmin = currentUserService.hasRole(com.transitflow.domain.enums.Role.TRANSPORT_ADMIN)
                || currentUserService.hasRole(com.transitflow.domain.enums.Role.SUPER_ADMIN);

        Booking booking = isAdmin
                ? bookingService.getRequiredBooking(ref)
                : bookingService.getRequiredBookingForPassenger(ref, userId);

        return ResponseEntity.ok(BookingResponse.from(booking));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('PASSENGER')")
    @Operation(summary = "List current passenger's bookings")
    public ResponseEntity<List<BookingResponse>> getMyBookings() {
        Passenger passenger = getRequiredPassenger();
        List<Booking> bookings = bookingService.listBookingsForPassenger(passenger.getId());
        return ResponseEntity.ok(bookings.stream().map(BookingResponse::from).toList());
    }
}
