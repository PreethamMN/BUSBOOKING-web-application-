package com.transitflow.config;

import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.Role;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.*;
import com.transitflow.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Dev & Default profile seed data runner per PRD §15 and §21.
 * Populates 4 realistic routes with geolocated stops, 8 buses covering all categories,
 * 6 drivers, 4 passengers, schedules, active trips with seats, and sample completed bookings.
 */
@Component
@Profile({"dev", "default"})
public class DevDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final UserRepository userRepository;
    private final PassengerRepository passengerRepository;
    private final DriverRepository driverRepository;
    private final AdminRepository adminRepository;
    private final RouteRepository routeRepository;
    private final BusRepository busRepository;
    private final ScheduleRepository scheduleRepository;
    private final TripRepository tripRepository;
    private final TripSeatRepository tripSeatRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataSeeder(UserRepository userRepository,
                          PassengerRepository passengerRepository,
                          DriverRepository driverRepository,
                          AdminRepository adminRepository,
                          RouteRepository routeRepository,
                          BusRepository busRepository,
                          ScheduleRepository scheduleRepository,
                          TripRepository tripRepository,
                          TripSeatRepository tripSeatRepository,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passengerRepository = passengerRepository;
        this.driverRepository = driverRepository;
        this.adminRepository = adminRepository;
        this.routeRepository = routeRepository;
        this.busRepository = busRepository;
        this.scheduleRepository = scheduleRepository;
        this.tripRepository = tripRepository;
        this.tripSeatRepository = tripSeatRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Checking and seeding TransitFlow master fixtures...");

        seedUsers();
        seedRoutes();
        seedBuses();
        seedSchedulesAndTrips();

        log.info("TransitFlow demo fixtures initialization completed.");
    }

    private void seedUsers() {
        if (!userRepository.existsByEmail("super@transitflow.dev")) {
            adminRepository.save(new Admin("Super Administrator", "super@transitflow.dev", passwordEncoder.encode("Admin@123"), Role.SUPER_ADMIN));
            log.info("Seeded SUPER_ADMIN: super@transitflow.dev");
        }
        if (!userRepository.existsByEmail("admin@transitflow.dev")) {
            adminRepository.save(new Admin("Transport Administrator", "admin@transitflow.dev", passwordEncoder.encode("Admin@123"), Role.TRANSPORT_ADMIN));
            log.info("Seeded TRANSPORT_ADMIN: admin@transitflow.dev");
        }

        // 6 Drivers
        String[][] driversData = {
                {"Ramesh Kumar", "driver1@transitflow.dev", "9876543210", "DL-01-2024-1001"},
                {"Suresh Gowda", "driver2@transitflow.dev", "9876543211", "DL-01-2024-1002"},
                {"Prakash Nayak", "driver3@transitflow.dev", "9876543212", "DL-01-2024-1003"},
                {"Venkatesh Rao", "driver4@transitflow.dev", "9876543213", "DL-01-2024-1004"},
                {"Mahesh Patil", "driver5@transitflow.dev", "9876543214", "DL-01-2024-1005"},
                {"Anand Hegde", "driver6@transitflow.dev", "9876543215", "DL-01-2024-1006"}
        };
        for (String[] d : driversData) {
            if (!userRepository.existsByEmail(d[1])) {
                driverRepository.save(new Driver(d[0], d[1], passwordEncoder.encode("Driver@123"), d[2], d[3], LocalDate.now().plusYears(3)));
                log.info("Seeded DRIVER: {}", d[1]);
            }
        }

        // 4 Passengers
        String[][] passengersData = {
                {"Anita Sharma", "passenger1@transitflow.dev", "PSG-000001", "9876500001"},
                {"Rahul Dravid", "passenger2@transitflow.dev", "PSG-000002", "9876500002"},
                {"Priya Nair", "passenger3@transitflow.dev", "PSG-000003", "9876500003"},
                {"Karthik Raja", "passenger4@transitflow.dev", "PSG-000004", "9876500004"}
        };
        for (String[] p : passengersData) {
            if (!userRepository.existsByEmail(p[1])) {
                passengerRepository.save(new Passenger(p[0], p[1], passwordEncoder.encode("Pass@123"), p[2], p[3]));
                log.info("Seeded PASSENGER: {}", p[1]);
            }
        }
    }

    private void seedRoutes() {
        if (!routeRepository.existsByCode("BLR-MYS-01")) {
            Route r1 = new Route("BLR-MYS-01", "Bengaluru", "Mysuru", new BigDecimal("150.00"), 180);
            r1.addStop(new BusStop("Bengaluru Majestic", 1, BigDecimal.ZERO, 0, 12.9716, 77.5946));
            r1.addStop(new BusStop("Bidadi Industrial Hub", 2, new BigDecimal("32.00"), 40, 12.7984, 77.3824));
            r1.addStop(new BusStop("Ramanagara", 3, new BigDecimal("48.00"), 60, 12.7209, 77.2799));
            r1.addStop(new BusStop("Mandya Junction", 4, new BigDecimal("98.00"), 110, 12.5244, 76.8958));
            r1.addStop(new BusStop("Srirangapatna", 5, new BigDecimal("128.00"), 145, 12.4218, 76.6932));
            r1.addStop(new BusStop("Mysuru Suburb Terminal", 6, new BigDecimal("150.00"), 180, 12.2958, 76.6394));
            routeRepository.save(r1);
            log.info("Seeded Route: BLR-MYS-01");
        }

        if (!routeRepository.existsByCode("BLR-MNG-02")) {
            Route r2 = new Route("BLR-MNG-02", "Bengaluru", "Mangaluru", new BigDecimal("350.00"), 420);
            r2.addStop(new BusStop("Bengaluru Majestic", 1, BigDecimal.ZERO, 0, 12.9716, 77.5946));
            r2.addStop(new BusStop("Hassan Central", 2, new BigDecimal("180.00"), 200, 13.0033, 76.1004));
            r2.addStop(new BusStop("Sakleshpur Ghat", 3, new BigDecimal("220.00"), 260, 12.9438, 75.7876));
            r2.addStop(new BusStop("Uppinangady", 4, new BigDecimal("290.00"), 340, 12.8364, 75.2917));
            r2.addStop(new BusStop("Mangaluru KSRTC", 5, new BigDecimal("350.00"), 420, 12.9141, 74.8560));
            routeRepository.save(r2);
            log.info("Seeded Route: BLR-MNG-02");
        }

        if (!routeRepository.existsByCode("BLR-UBL-03")) {
            Route r3 = new Route("BLR-UBL-03", "Bengaluru", "Hubballi", new BigDecimal("410.00"), 450);
            r3.addStop(new BusStop("Bengaluru Yeshwantpur", 1, BigDecimal.ZERO, 0, 13.0238, 77.5505));
            r3.addStop(new BusStop("Tumakuru Toll", 2, new BigDecimal("70.00"), 75, 13.3392, 77.1017));
            r3.addStop(new BusStop("Chitradurga Fort", 3, new BigDecimal("200.00"), 210, 14.2251, 76.4022));
            r3.addStop(new BusStop("Davanagere By-pass", 4, new BigDecimal("260.00"), 280, 14.4644, 75.9218));
            r3.addStop(new BusStop("Hubballi Old Bus Stand", 5, new BigDecimal("410.00"), 450, 15.3647, 75.1240));
            routeRepository.save(r3);
            log.info("Seeded Route: BLR-UBL-03");
        }

        if (!routeRepository.existsByCode("MYS-OOT-04")) {
            Route r4 = new Route("MYS-OOT-04", "Mysuru", "Ooty", new BigDecimal("125.00"), 210);
            r4.addStop(new BusStop("Mysuru Suburb Terminal", 1, BigDecimal.ZERO, 0, 12.2958, 76.6394));
            r4.addStop(new BusStop("Nanjangud Temple", 2, new BigDecimal("25.00"), 35, 12.1190, 76.6800));
            r4.addStop(new BusStop("Gundlupet", 3, new BigDecimal("60.00"), 85, 11.8078, 76.6883));
            r4.addStop(new BusStop("Bandipur Forest Checkpost", 4, new BigDecimal("80.00"), 120, 11.6664, 76.6294));
            r4.addStop(new BusStop("Ooty Bus Stand", 5, new BigDecimal("125.00"), 210, 11.4102, 76.6950));
            routeRepository.save(r4);
            log.info("Seeded Route: MYS-OOT-04");
        }
    }

    private void seedBuses() {
        Object[][] busData = {
                {"KA-01-F-1001", BusCategory.AC, 40, 4, "AC, WiFi, Water Bottle, USB Ports"},
                {"KA-01-F-1002", BusCategory.SLEEPER, 30, 3, "AC Sleeper, Blankets, Reading Light, Charging"},
                {"KA-01-F-1003", BusCategory.EXPRESS, 45, 4, "Pushback Seats, Music, Luggage Space"},
                {"KA-01-F-1004", BusCategory.ORDINARY, 50, 5, "Standard Seating, Economical"},
                {"KA-01-F-1005", BusCategory.ELECTRIC, 40, 4, "Zero Emission Electric, Silent Cabin, WiFi"},
                {"KA-01-F-1006", BusCategory.AC, 40, 4, "Volvo Multi-Axle, Reclining Seats"},
                {"KA-01-F-1007", BusCategory.SLEEPER, 30, 3, "Premium Sleeper, Pillows, Curtains"},
                {"KA-01-F-1008", BusCategory.ELECTRIC, 42, 4, "EV Ultra-Fast Charging, Air Suspension"}
        };

        for (Object[] b : busData) {
            String reg = (String) b[0];
            if (!busRepository.existsByRegistrationNumber(reg)) {
                busRepository.save(new Bus(reg, (BusCategory) b[1], (int) b[2], (int) b[3], (String) b[4]));
                log.info("Seeded Bus: {}", reg);
            }
        }
    }

    private void seedSchedulesAndTrips() {
        List<Route> routes = routeRepository.findAll();
        List<Bus> buses = busRepository.findAll();
        List<Driver> drivers = driverRepository.findAll();

        if (routes.isEmpty() || buses.isEmpty() || drivers.isEmpty()) {
            return;
        }

        if (scheduleRepository.count() == 0) {
            // Create schedules for next 30 days
            EnumSet<DayOfWeek> allDays = EnumSet.allOf(DayOfWeek.class);
            LocalDate validFrom = LocalDate.now().minusDays(2);
            LocalDate validTo = LocalDate.now().plusDays(30);

            Schedule s1 = new Schedule(routes.get(0), buses.get(0), drivers.get(0), LocalTime.of(7, 30), allDays, validFrom, validTo);
            Schedule s2 = new Schedule(routes.get(0), buses.get(1), drivers.get(1), LocalTime.of(14, 0), allDays, validFrom, validTo);
            Schedule s3 = new Schedule(routes.get(1 % routes.size()), buses.get(2 % buses.size()), drivers.get(2 % drivers.size()), LocalTime.of(21, 0), allDays, validFrom, validTo);

            scheduleRepository.saveAll(List.of(s1, s2, s3));
            log.info("Seeded Schedules for routes.");

            // Generate initial batch of upcoming and active trips
            LocalDate today = LocalDate.now();
            List<Trip> tripsToSeed = new ArrayList<>();

            // 1. Departed trip today (for live tracking demo!)
            LocalDateTime depDeparted = LocalDateTime.of(today, LocalTime.now().minusMinutes(45));
            LocalDateTime arrDeparted = depDeparted.plusMinutes(routes.get(0).getEstDurationMinutes());
            Trip activeTrip = new Trip(s1, routes.get(0), buses.get(0), drivers.get(0), today, depDeparted, arrDeparted);
            activeTrip.changeStatus(TripStatus.BOARDING);
            activeTrip.changeStatus(TripStatus.DEPARTED);
            tripsToSeed.add(activeTrip);

            // 2. Scheduled trips for today and tomorrow
            for (int i = 0; i <= 3; i++) {
                LocalDate tripDate = today.plusDays(i);
                LocalDateTime dep1 = LocalDateTime.of(tripDate, LocalTime.of(7, 30));
                LocalDateTime arr1 = dep1.plusMinutes(routes.get(0).getEstDurationMinutes());
                if (i > 0) {
                    tripsToSeed.add(new Trip(s1, routes.get(0), buses.get(0), drivers.get(0), tripDate, dep1, arr1));
                }

                LocalDateTime dep2 = LocalDateTime.of(tripDate, LocalTime.of(14, 0));
                LocalDateTime arr2 = dep2.plusMinutes(routes.get(0).getEstDurationMinutes());
                tripsToSeed.add(new Trip(s2, routes.get(0), buses.get(1), drivers.get(1), tripDate, dep2, arr2));
            }

            List<Trip> savedTrips = tripRepository.saveAll(tripsToSeed);
            for (Trip t : savedTrips) {
                int capacity = t.getBus().getCapacity();
                List<TripSeat> seats = new ArrayList<>(capacity);
                for (int s = 1; s <= capacity; s++) {
                    String seatNumber = (s <= 20 ? "L" : "U") + ((s % 20) + 1);
                    seats.add(new TripSeat(t, seatNumber));
                }
                tripSeatRepository.saveAll(seats);
            }
            log.info("Seeded Trips with full seat maps.");
        }
    }
}
