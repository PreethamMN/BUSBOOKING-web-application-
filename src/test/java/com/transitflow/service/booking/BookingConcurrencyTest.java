package com.transitflow.service.booking;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.BusStatus;
import com.transitflow.domain.enums.Role;
import com.transitflow.domain.enums.SeatStatus;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.*;
import com.transitflow.exception.SeatUnavailableException;
import com.transitflow.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
public class BookingConcurrencyTest {

    @Autowired
    private SeatService seatService;

    @Autowired
    private TripRepository tripRepository;

    @Autowired
    private TripSeatRepository tripSeatRepository;

    @Autowired
    private RouteRepository routeRepository;

    @Autowired
    private BusRepository busRepository;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private PassengerRepository passengerRepository;

    @Autowired
    private BookingRepository bookingRepository;

    private Trip testTrip;
    private List<Passenger> passengers = new ArrayList<>();

    @BeforeEach
    void setUp() {
        Route route = new Route("BLR-MYS-CONC", "Bangalore", "Mysore", new BigDecimal("145.00"), 180);
        route = routeRepository.save(route);

        Bus bus = new Bus("KA-01-CONC-99", BusCategory.AC, 40, 4, "AC, WiFi");
        bus = busRepository.save(bus);

        Driver driver = new Driver("Conc Driver", "driver.conc@example.com", "$2a$10$encPassword", "+919888877771",
                "DL-CONC-001", LocalDate.now().plusYears(2));
        driver = driverRepository.save(driver);

        LocalDate journeyDate = LocalDate.now().plusDays(2);
        testTrip = new Trip(null, route, bus, driver, journeyDate,
                journeyDate.atTime(8, 0),
                journeyDate.atTime(11, 30));
        testTrip = tripRepository.save(testTrip);

        TripSeat seat = new TripSeat(testTrip, "1A");
        tripSeatRepository.save(seat);

        passengers.clear();
        for (int i = 1; i <= 10; i++) {
            Passenger p = new Passenger("Passenger " + i, "p" + i + ".conc@example.com", "$2a$10$encPassword", "PC-CONC-" + i, "+91980000000" + i);
            passengers.add(passengerRepository.save(p));
        }
    }

    @Test
    @DisplayName("Concurrency: 10 threads trying to hold the exact same seat 1A - exactly 1 succeeds, 9 fail with SeatUnavailableException")
    void testConcurrentSeatHold() throws InterruptedException {
        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            final Passenger passenger = passengers.get(i);
            executor.submit(() -> {
                readyLatch.countDown();
                try {
                    startLatch.await();
                    seatService.holdSeats(testTrip.getId(), List.of("1A"), passenger);
                    successCount.incrementAndGet();
                } catch (SeatUnavailableException ex) {
                    conflictCount.incrementAndGet();
                } catch (Exception ex) {
                    // unexpected error
                    ex.printStackTrace();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        readyLatch.await(5, TimeUnit.SECONDS);
        startLatch.countDown(); // Start all threads at the exact same instant
        boolean completed = doneLatch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        assertThat(completed).isTrue();
        assertThat(successCount.get()).isEqualTo(1);
        assertThat(conflictCount.get()).isEqualTo(9);

        // Verify that exactly 1 seat in DB is in HELD state
        TripSeat updatedSeat = tripSeatRepository.findByTripIdAndSeatNumber(testTrip.getId(), "1A").orElseThrow();
        assertThat(updatedSeat.getStatus()).isEqualTo(SeatStatus.HELD);
        assertThat(updatedSeat.getHeldUntil()).isNotNull();
        assertThat(updatedSeat.getBookingId()).isNotNull();
    }
}
