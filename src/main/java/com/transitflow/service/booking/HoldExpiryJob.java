package com.transitflow.service.booking;

import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.BookingSeat;
import com.transitflow.repository.BookingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Scheduled background task releasing unconfirmed seat holds whose expiry window has elapsed per PRD §11.
 */
@Component
public class HoldExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(HoldExpiryJob.class);

    private final BookingRepository bookingRepository;
    private final Clock clock;

    public HoldExpiryJob(BookingRepository bookingRepository, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.clock = clock;
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public int releaseExpiredHolds() {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Booking> expiredBookings = bookingRepository.findExpiredPendingBookings(BookingStatus.PENDING_PAYMENT, now);

        if (expiredBookings.isEmpty()) {
            return 0;
        }

        int expiredCount = 0;
        for (Booking booking : expiredBookings) {
            booking.expire();
            for (BookingSeat bs : booking.getBookingSeats()) {
                if (bs.getTripSeat() != null) {
                    bs.getTripSeat().releaseIfHeldBy(booking.getId());
                }
            }
            bookingRepository.save(booking);
            expiredCount++;
            log.info("Expired unconfirmed hold for booking {} ({} seats released)",
                    booking.getReference(), booking.getBookingSeats().size());
        }

        return expiredCount;
    }
}
