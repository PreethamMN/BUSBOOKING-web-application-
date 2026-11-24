package com.transitflow.config;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.Role;
import com.transitflow.domain.model.Bus;
import com.transitflow.domain.model.BusStop;
import com.transitflow.domain.model.Driver;
import com.transitflow.domain.model.Passenger;
import com.transitflow.domain.model.Route;
import com.transitflow.domain.model.Trip;
import com.transitflow.domain.model.TripSeat;
import com.transitflow.repository.BusRepository;
import com.transitflow.repository.DriverRepository;
import com.transitflow.repository.PassengerRepository;
import com.transitflow.repository.RouteRepository;
import com.transitflow.repository.TripRepository;
import com.transitflow.repository.TripSeatRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Performance benchmark data generator creating high-volume operational test fixtures per PRD §7 and §15.
 * Activated via Spring profile {@code --spring.profiles.active=perf}.
 */
@Component
@Profile("perf")
public class PerformanceDataGenerator implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PerformanceDataGenerator.class);

    private final RouteRepository routeRepository;
    private final BusRepository busRepository;
    private final DriverRepository driverRepository;
    private final TripRepository tripRepository;
    private final TripSeatRepository tripSeatRepository;
    private final PassengerRepository passengerRepository;
    private final PasswordEncoder passwordEncoder;

    public PerformanceDataGenerator(RouteRepository routeRepository,
                                    BusRepository busRepository,
                                    DriverRepository driverRepository,
                                    TripRepository tripRepository,
                                    TripSeatRepository tripSeatRepository,
                                    PassengerRepository passengerRepository,
                                    PasswordEncoder passwordEncoder) {
        this.routeRepository = routeRepository;
        this.busRepository = busRepository;
        this.driverRepository = driverRepository;
        this.tripRepository = tripRepository;
        this.tripSeatRepository = tripSeatRepository;
        this.passengerRepository = passengerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        log.info("================================================================================");
        log.info("Starting TransitFlow Performance Benchmark Data Generation (--spring.profiles.active=perf)");
        log.info("Target: 1,000 Trips and 50,000 Trip Seats per PRD §7");
        log.info("================================================================================");

        long startMs = System.currentTimeMillis();

        // 1. Create or fetch base routes
        Route route = routeRepository.findByCode("PERF-RT-01").orElseGet(() -> {
            Route r = new Route("PERF-RT-01", "Bengaluru", "Chennai", new BigDecimal("350.00"), 360);
            r.addStop(new BusStop("Bengaluru Majestic", 1, BigDecimal.ZERO, 0, 12.9716, 77.5946));
            r.addStop(new BusStop("Hosur Hub", 2, new BigDecimal("45.00"), 60, 12.7409, 77.8253));
            r.addStop(new BusStop("Vellore Bypass", 3, new BigDecimal("215.00"), 210, 12.9165, 79.1325));
            r.addStop(new BusStop("Chennai Koyambedu", 4, new BigDecimal("350.00"), 360, 13.0694, 80.1948));
            return routeRepository.save(r);
        });

        // 2. Create pool of buses
        List<Bus> buses = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            String reg = String.format("KA-01-PF-%04d", i);
            Bus b = busRepository.findByRegistrationNumber(reg).orElseGet(() ->
                    busRepository.save(new Bus(reg, BusCategory.AC, 50, 4, "WiFi, Charging, Water")));
            buses.add(b);
        }

        // 3. Create pool of drivers
        List<Driver> drivers = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            final int driverIndex = i;
            String lic = String.format("DL-PERF-%04d", driverIndex);
            String email = String.format("driver.perf%d@transitflow.dev", driverIndex);
            Driver d = driverRepository.findByLicenceNumber(lic).orElseGet(() ->
                    driverRepository.save(new Driver(
                            "Perf Pilot " + driverIndex,
                            email,
                            passwordEncoder.encode("SecretPass@1"),
                            "98000" + String.format("%05d", driverIndex),
                            lic,
                            LocalDate.now().plusYears(3)
                    )));
            drivers.add(d);
        }

        // 4. Batch generate 1,000 trips and 50,000 seats
        long existingTrips = tripRepository.count();
        if (existingTrips < 1000) {
            log.info("Generating batch trips and seat inventories...");
            LocalDate baseDate = LocalDate.now();
            List<Trip> tripsToSave = new ArrayList<>(1000);

            for (int t = 1; t <= 1000; t++) {
                LocalDate tripDate = baseDate.plusDays(t % 50);
                LocalTime depTime = LocalTime.of(6 + (t % 16), (t % 4) * 15);
                LocalDateTime dep = LocalDateTime.of(tripDate, depTime);
                LocalDateTime arr = dep.plusMinutes(route.getEstDurationMinutes());

                Bus bus = buses.get(t % buses.size());
                Driver driver = drivers.get(t % drivers.size());

                Trip trip = new Trip(null, route, bus, driver, tripDate, dep, arr);
                tripsToSave.add(trip);
            }

            List<Trip> savedTrips = tripRepository.saveAll(tripsToSave);
            log.info("Successfully persisted 1,000 Trips. Now generating 50,000 TripSeats...");

            List<TripSeat> seatsToSave = new ArrayList<>(50000);
            for (Trip savedTrip : savedTrips) {
                for (int s = 1; s <= 50; s++) {
                    String seatNum = (s <= 25 ? "L" : "U") + ((s % 25) + 1);
                    seatsToSave.add(new TripSeat(savedTrip, seatNum));
                }
            }
            tripSeatRepository.saveAll(seatsToSave);
            log.info("Successfully persisted 50,000 TripSeats.");
        }

        long elapsedMs = System.currentTimeMillis() - startMs;
        log.info("================================================================================");
        log.info("Performance Benchmark Fixture Generation Completed in {} ms ({} seconds)",
                elapsedMs, elapsedMs / 1000.0);
        log.info("Trip count in database: {}", tripRepository.count());
        log.info("TripSeat count in database: {}", tripSeatRepository.count());
        log.info("================================================================================");
    }
}
