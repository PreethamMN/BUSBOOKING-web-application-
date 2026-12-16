package com.transitflow.web;

import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.enums.PaymentMethod;
import com.transitflow.domain.enums.PaymentStatus;
import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.BusStop;
import com.transitflow.domain.model.Passenger;
import com.transitflow.domain.model.Payment;
import com.transitflow.domain.model.Ticket;
import com.transitflow.dto.PaymentForm;
import com.transitflow.dto.tracking.TripTrackingDto;
import com.transitflow.exception.ConflictException;
import com.transitflow.exception.HoldExpiredException;
import com.transitflow.exception.PastJourneyDateException;
import com.transitflow.exception.SeatUnavailableException;
import com.transitflow.exception.ValidationException;
import com.transitflow.repository.PassengerRepository;
import com.transitflow.service.auth.CurrentUserService;
import com.transitflow.service.booking.BookingService;
import com.transitflow.service.booking.SeatService;
import com.transitflow.service.cancellation.CancellationService;
import com.transitflow.service.fare.FareBreakdown;
import com.transitflow.service.fare.FareService;
import com.transitflow.service.pdf.PaymentReceiptPdfBuilder;
import com.transitflow.service.pdf.TicketPdfBuilder;
import com.transitflow.service.payment.PaymentResult;
import com.transitflow.service.tracking.TrackingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Web controller handling the passenger booking journey:
 * seat selection -> seat hold -> checkout -> payment simulation -> ticket view -> booking history.
 */
@Controller
@RequestMapping("/passenger/bookings")
@PreAuthorize("hasRole('PASSENGER')")
public class PassengerBookingController {

    private final SeatService seatService;
    private final BookingService bookingService;
    private final FareService fareService;
    private final com.transitflow.service.cancellation.CancellationService cancellationService;
    private final com.transitflow.service.transport.RouteService routeService;
    private final CurrentUserService currentUserService;
    private final PassengerRepository passengerRepository;
    private final TrackingService trackingService;
    private final Clock clock;

    public PassengerBookingController(SeatService seatService,
                                      BookingService bookingService,
                                      FareService fareService,
                                      com.transitflow.service.cancellation.CancellationService cancellationService,
                                      com.transitflow.service.transport.RouteService routeService,
                                      CurrentUserService currentUserService,
                                      PassengerRepository passengerRepository,
                                      TrackingService trackingService,
                                      Clock clock) {
        this.seatService = seatService;
        this.bookingService = bookingService;
        this.fareService = fareService;
        this.cancellationService = cancellationService;
        this.routeService = routeService;
        this.currentUserService = currentUserService;
        this.passengerRepository = passengerRepository;
        this.trackingService = trackingService;
        this.clock = clock;
    }

    private Passenger getRequiredPassenger() {
        Long userId = currentUserService.getRequiredCurrentUserId();
        return passengerRepository.findById(userId)
                .orElseThrow(() -> new ValidationException("Authenticated user is not registered as a Passenger"));
    }

    @PostMapping({"", "/hold"})
    public String holdSeats(@RequestParam Long tripId,
                            @RequestParam(name = "seatNumbers", required = false) List<String> seatNumbers,
                            RedirectAttributes ra) {
        if (seatNumbers == null || seatNumbers.isEmpty()) {
            ra.addFlashAttribute("errorMessage", "Please select at least one seat to continue.");
            return "redirect:/search/trips/" + tripId + "/seats";
        }

        Passenger passenger = getRequiredPassenger();
        try {
            Booking booking = seatService.holdSeats(tripId, seatNumbers, passenger);
            return "redirect:/passenger/bookings/" + booking.getReference() + "/checkout";
        } catch (ConflictException | ValidationException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/search/trips/" + tripId + "/seats";
        }
    }

    @GetMapping("/{reference}/checkout")
    public String checkout(@PathVariable String reference, Model model, RedirectAttributes ra) {
        Passenger passenger = getRequiredPassenger();
        Booking booking = bookingService.getRequiredBookingForPassenger(reference, passenger.getId());

        if (booking.isConfirmed()) {
            return "redirect:/passenger/bookings/" + reference + "/confirmation";
        }
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            ra.addFlashAttribute("infoMessage", "Booking reference " + reference + " has status: " + booking.getStatus());
            return "redirect:/passenger/bookings";
        }

        LocalDateTime now = LocalDateTime.now(clock);
        if (booking.isHoldExpired(now)) {
            ra.addFlashAttribute("errorMessage", "Seat hold expired. Please choose your seats again.");
            return "redirect:/search/trips/" + booking.getTrip().getId() + "/seats";
        }

        FareBreakdown fareBreakdown = fareService.quote(booking.getTrip(), booking.getBookingSeats().size());
        PaymentForm paymentForm = new PaymentForm(PaymentMethod.UPI, "SUCCESS", UUID.randomUUID().toString());

        model.addAttribute("booking", booking);
        model.addAttribute("fareBreakdown", fareBreakdown);
        model.addAttribute("paymentForm", paymentForm);
        model.addAttribute("paymentMethods", PaymentMethod.values());
        model.addAttribute("holdExpiresAt", booking.getHoldExpiresAt());
        return "passenger/checkout";
    }

    @PostMapping("/{reference}/pay")
    public String pay(@PathVariable String reference,
                      @Valid @ModelAttribute("paymentForm") PaymentForm form,
                      BindingResult br,
                      Model model,
                      RedirectAttributes ra) {
        Passenger passenger = getRequiredPassenger();

        if (br.hasErrors()) {
            Booking booking = bookingService.getRequiredBookingForPassenger(reference, passenger.getId());
            FareBreakdown fareBreakdown = fareService.quote(booking.getTrip(), booking.getBookingSeats().size());
            model.addAttribute("booking", booking);
            model.addAttribute("fareBreakdown", fareBreakdown);
            model.addAttribute("paymentMethods", PaymentMethod.values());
            model.addAttribute("holdExpiresAt", booking.getHoldExpiresAt());
            return "passenger/checkout";
        }

        try {
            PaymentResult result = bookingService.pay(reference, form, passenger);
            return switch (result) {
                case PaymentResult.PaymentSuccess s -> {
                    ra.addFlashAttribute("successMessage", "Payment of ₹" + s.amount() + " successful! Booking confirmed.");
                    yield "redirect:/passenger/bookings/" + reference + "/confirmation";
                }
                case PaymentResult.PaymentFailure f -> {
                    ra.addFlashAttribute("errorMessage", "Payment failed: " + f.reason());
                    yield "redirect:/passenger/bookings/" + reference + "/checkout";
                }
                case PaymentResult.PaymentPending p -> {
                    ra.addFlashAttribute("warningMessage", "Payment pending with gateway reference: " + p.reference());
                    yield "redirect:/passenger/bookings/" + reference + "/checkout";
                }
            };
        } catch (HoldExpiredException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/search";
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/passenger/bookings/" + reference + "/checkout";
        }
    }

    @GetMapping("/{reference}/confirmation")
    public String confirmation(@PathVariable String reference, Model model) {
        Passenger passenger = getRequiredPassenger();
        Booking booking = bookingService.getRequiredBookingForPassenger(reference, passenger.getId());
        Ticket ticket = bookingService.getTicket(reference);

        model.addAttribute("booking", booking);
        model.addAttribute("ticket", ticket);
        return "passenger/confirmation";
    }

    @GetMapping("/{reference}/ticket")
    public String ticket(@PathVariable String reference, Model model) {
        Passenger passenger = getRequiredPassenger();
        Booking booking = bookingService.getRequiredBookingForPassenger(reference, passenger.getId());
        Ticket ticket = bookingService.getTicket(reference);
        List<Payment> payments = bookingService.listPayments(booking.getId());

        model.addAttribute("booking", booking);
        model.addAttribute("ticket", ticket);
        model.addAttribute("payments", payments);
        return "passenger/ticket";
    }

    @GetMapping("/{reference}/ticket.pdf")
    public ResponseEntity<byte[]> downloadTicketPdf(@PathVariable String reference) {
        Passenger passenger = getRequiredPassenger();
        Booking booking = bookingService.getRequiredBookingForPassenger(reference, passenger.getId());
        Ticket ticket = bookingService.getTicket(reference);
        com.transitflow.domain.model.Route route = routeService.getRouteById(booking.getTrip().getRoute().getId());
        List<BusStop> stops = route.getStops();

        byte[] pdfBytes = new TicketPdfBuilder()
                .booking(booking)
                .ticket(ticket)
                .stops(stops)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"ticket-" + reference + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @GetMapping("/{reference}/receipt.pdf")
    public ResponseEntity<byte[]> downloadReceiptPdf(@PathVariable String reference) {
        Passenger passenger = getRequiredPassenger();
        Booking booking = bookingService.getRequiredBookingForPassenger(reference, passenger.getId());
        List<Payment> payments = bookingService.listPayments(booking.getId());
        Payment successfulPayment = payments.stream()
                .filter(p -> p.getStatus() == PaymentStatus.SUCCESS || p.getStatus() == PaymentStatus.REFUNDED)
                .findFirst()
                .orElse(payments.isEmpty() ? null : payments.get(0));

        byte[] pdfBytes = new PaymentReceiptPdfBuilder()
                .booking(booking)
                .payment(successfulPayment)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"receipt-" + reference + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @GetMapping("/{reference}/cancel")
    public String cancelPreview(@PathVariable String reference, Model model, RedirectAttributes ra) {
        Passenger passenger = getRequiredPassenger();
        Booking booking = bookingService.getRequiredBookingForPassenger(reference, passenger.getId());

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            ra.addFlashAttribute("errorMessage", "Only confirmed bookings can be cancelled.");
            return "redirect:/passenger/bookings";
        }

        try {
            com.transitflow.service.cancellation.CancellationQuote quote = cancellationService.quote(reference, passenger);
            model.addAttribute("booking", booking);
            model.addAttribute("quote", quote);
            return "passenger/cancel-preview";
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/passenger/bookings";
        }
    }

    @PostMapping("/{reference}/cancel")
    public String cancelBooking(@PathVariable String reference,
                                @RequestParam(name = "reason", required = false) String reason,
                                RedirectAttributes ra) {
        Passenger passenger = getRequiredPassenger();
        try {
            cancellationService.cancel(reference, reason, passenger);
            ra.addFlashAttribute("successMessage", "Booking " + reference + " cancelled successfully. Refund initiated.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/passenger/bookings";
    }

    @GetMapping
    public String myBookings(Model model) {
        Passenger passenger = getRequiredPassenger();
        List<Booking> bookings = bookingService.listBookingsForPassenger(passenger.getId());

        LocalDateTime now = LocalDateTime.now(clock);
        List<Booking> upcomingBookings = bookings.stream()
                .filter(b -> b.isConfirmed() && b.getTrip().getDepartureAt().isAfter(now))
                .toList();

        List<Booking> cancelledBookings = bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.CANCELLED)
                .toList();

        List<Booking> pastBookings = bookings.stream()
                .filter(b -> b.getStatus() != BookingStatus.CANCELLED && (!b.isConfirmed() || !b.getTrip().getDepartureAt().isAfter(now)))
                .toList();

        model.addAttribute("upcomingBookings", upcomingBookings);
        model.addAttribute("pastBookings", pastBookings);
        model.addAttribute("cancelledBookings", cancelledBookings);
        model.addAttribute("allBookings", bookings);
        return "passenger/bookings";
    }

    @GetMapping("/{reference}/track")
    public String trackBus(@PathVariable("reference") String reference, Model model) {
        Passenger passenger = getRequiredPassenger();
        Booking booking = bookingService.getRequiredBookingForPassenger(reference, passenger.getId());

        TripTrackingDto tracking = trackingService.getTripTracking(booking.getTrip().getId());

        model.addAttribute("booking", booking);
        model.addAttribute("tracking", tracking);
        return "passenger/track";
    }
}
