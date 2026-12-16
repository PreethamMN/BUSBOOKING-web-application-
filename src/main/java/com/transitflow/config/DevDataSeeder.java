package com.transitflow.config;

import com.transitflow.domain.enums.BusCategory;
import com.transitflow.domain.enums.Role;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.*;
import com.transitflow.repository.*;
import com.transitflow.service.transport.SeatLayoutGenerator;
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
import java.util.EnumSet;
import java.util.List;

/**
 * Dev & Default profile seed data runner per PRD §15 and §21.
 * Idempotently populates bidirectional regional routes with geolocated stops,
 * fleet buses covering all categories, drivers, passengers, and non-overlapping schedules.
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
    private final SeatLayoutGenerator seatLayoutGenerator;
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
                         SeatLayoutGenerator seatLayoutGenerator,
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
        this.seatLayoutGenerator = seatLayoutGenerator;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Checking and seeding TransitFlow master fixtures...");

        seedUsers();
        seedRoutes();
        seedBuses();
        seedSchedulesAndDemoTrip();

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

        // 10 Drivers (ensuring dedicated non-overlapping shifts across all routes)
        String[][] driversData = {
                {"Ramesh Kumar", "driver1@transitflow.dev", "9876543210", "DL-01-2024-1001"},
                {"Suresh Gowda", "driver2@transitflow.dev", "9876543211", "DL-01-2024-1002"},
                {"Prakash Nayak", "driver3@transitflow.dev", "9876543212", "DL-01-2024-1003"},
                {"Venkatesh Rao", "driver4@transitflow.dev", "9876543213", "DL-01-2024-1004"},
                {"Mahesh Patil", "driver5@transitflow.dev", "9876543214", "DL-01-2024-1005"},
                {"Anand Hegde", "driver6@transitflow.dev", "9876543215", "DL-01-2024-1006"},
                {"Kiran Shetty", "driver7@transitflow.dev", "9876543216", "DL-01-2024-1007"},
                {"Manjunath Bhat", "driver8@transitflow.dev", "9876543217", "DL-01-2024-1008"},
                {"Arjun Murthy", "driver9@transitflow.dev", "9876543218", "DL-01-2024-1009"},
                {"Deepak Kulkarni", "driver10@transitflow.dev", "9876543219", "DL-01-2024-1010"}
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

        // Return & additional popular corridor routes
        if (!routeRepository.existsByCode("MYS-BLR-05")) {
            Route r5 = new Route("MYS-BLR-05", "Mysuru", "Bengaluru", new BigDecimal("150.00"), 180);
            r5.addStop(new BusStop("Mysuru Suburb Terminal", 1, BigDecimal.ZERO, 0, 12.2958, 76.6394));
            r5.addStop(new BusStop("Srirangapatna", 2, new BigDecimal("22.00"), 35, 12.4218, 76.6932));
            r5.addStop(new BusStop("Mandya Junction", 3, new BigDecimal("52.00"), 70, 12.5244, 76.8958));
            r5.addStop(new BusStop("Ramanagara", 4, new BigDecimal("102.00"), 120, 12.7209, 77.2799));
            r5.addStop(new BusStop("Bidadi Industrial Hub", 5, new BigDecimal("118.00"), 140, 12.7984, 77.3824));
            r5.addStop(new BusStop("Bengaluru Majestic", 6, new BigDecimal("150.00"), 180, 12.9716, 77.5946));
            routeRepository.save(r5);
            log.info("Seeded Route: MYS-BLR-05");
        }

        if (!routeRepository.existsByCode("MNG-BLR-06")) {
            Route r6 = new Route("MNG-BLR-06", "Mangaluru", "Bengaluru", new BigDecimal("350.00"), 420);
            r6.addStop(new BusStop("Mangaluru KSRTC", 1, BigDecimal.ZERO, 0, 12.9141, 74.8560));
            r6.addStop(new BusStop("Uppinangady", 2, new BigDecimal("60.00"), 80, 12.8364, 75.2917));
            r6.addStop(new BusStop("Sakleshpur Ghat", 3, new BigDecimal("130.00"), 160, 12.9438, 75.7876));
            r6.addStop(new BusStop("Hassan Central", 4, new BigDecimal("170.00"), 220, 13.0033, 76.1004));
            r6.addStop(new BusStop("Bengaluru Majestic", 5, new BigDecimal("350.00"), 420, 12.9716, 77.5946));
            routeRepository.save(r6);
            log.info("Seeded Route: MNG-BLR-06");
        }

        if (!routeRepository.existsByCode("UBL-BLR-07")) {
            Route r7 = new Route("UBL-BLR-07", "Hubballi", "Bengaluru", new BigDecimal("410.00"), 450);
            r7.addStop(new BusStop("Hubballi Old Bus Stand", 1, BigDecimal.ZERO, 0, 15.3647, 75.1240));
            r7.addStop(new BusStop("Davanagere By-pass", 2, new BigDecimal("150.00"), 170, 14.4644, 75.9218));
            r7.addStop(new BusStop("Chitradurga Fort", 3, new BigDecimal("210.00"), 240, 14.2251, 76.4022));
            r7.addStop(new BusStop("Tumakuru Toll", 4, new BigDecimal("340.00"), 375, 13.3392, 77.1017));
            r7.addStop(new BusStop("Bengaluru Yeshwantpur", 5, new BigDecimal("410.00"), 450, 13.0238, 77.5505));
            routeRepository.save(r7);
            log.info("Seeded Route: UBL-BLR-07");
        }

        if (!routeRepository.existsByCode("OOT-MYS-08")) {
            Route r8 = new Route("OOT-MYS-08", "Ooty", "Mysuru", new BigDecimal("125.00"), 210);
            r8.addStop(new BusStop("Ooty Bus Stand", 1, BigDecimal.ZERO, 0, 11.4102, 76.6950));
            r8.addStop(new BusStop("Bandipur Forest Checkpost", 2, new BigDecimal("45.00"), 90, 11.6664, 76.6294));
            r8.addStop(new BusStop("Gundlupet", 3, new BigDecimal("65.00"), 125, 11.8078, 76.6883));
            r8.addStop(new BusStop("Nanjangud Temple", 4, new BigDecimal("100.00"), 175, 12.1190, 76.6800));
            r8.addStop(new BusStop("Mysuru Suburb Terminal", 5, new BigDecimal("125.00"), 210, 12.2958, 76.6394));
            routeRepository.save(r8);
            log.info("Seeded Route: OOT-MYS-08");
        }

        if (!routeRepository.existsByCode("BLR-MAA-09")) {
            Route r9 = new Route("BLR-MAA-09", "Bengaluru", "Chennai", new BigDecimal("350.00"), 360);
            r9.addStop(new BusStop("Bengaluru Majestic", 1, BigDecimal.ZERO, 0, 12.9716, 77.5946));
            r9.addStop(new BusStop("Hosur Hub", 2, new BigDecimal("45.00"), 60, 12.7409, 77.8253));
            r9.addStop(new BusStop("Vellore Bypass", 3, new BigDecimal("215.00"), 210, 12.9165, 79.1325));
            r9.addStop(new BusStop("Chennai Koyambedu", 4, new BigDecimal("350.00"), 360, 13.0694, 80.1948));
            routeRepository.save(r9);
            log.info("Seeded Route: BLR-MAA-09");
        }

        if (!routeRepository.existsByCode("MAA-BLR-10")) {
            Route r10 = new Route("MAA-BLR-10", "Chennai", "Bengaluru", new BigDecimal("350.00"), 360);
            r10.addStop(new BusStop("Chennai Koyambedu", 1, BigDecimal.ZERO, 0, 13.0694, 80.1948));
            r10.addStop(new BusStop("Vellore Bypass", 2, new BigDecimal("135.00"), 150, 12.9165, 79.1325));
            r10.addStop(new BusStop("Hosur Hub", 3, new BigDecimal("305.00"), 300, 12.7409, 77.8253));
            r10.addStop(new BusStop("Bengaluru Majestic", 4, new BigDecimal("350.00"), 360, 12.9716, 77.5946));
            routeRepository.save(r10);
            log.info("Seeded Route: MAA-BLR-10");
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
                {"KA-01-F-1008", BusCategory.ELECTRIC, 42, 4, "EV Ultra-Fast Charging, Air Suspension"},
                {"KA-01-F-1009", BusCategory.AC, 40, 4, "AC Executive, Reading Lights, WiFi"},
                {"KA-01-F-1010", BusCategory.SLEEPER, 30, 3, "Luxury Sleeper, Individual AC Vents, Charging"}
        };

        for (Object[] b : busData) {
            String reg = (String) b[0];
            if (!busRepository.existsByRegistrationNumber(reg)) {
                busRepository.save(new Bus(reg, (BusCategory) b[1], (int) b[2], (int) b[3], (String) b[4]));
                log.info("Seeded Bus: {}", reg);
            }
        }
    }

    private void seedSchedulesAndDemoTrip() {
        EnumSet<DayOfWeek> allDays = EnumSet.allOf(DayOfWeek.class);
        LocalDate validFrom = LocalDate.now().minusDays(2);
        LocalDate validTo = LocalDate.now().plusDays(45);

        // Bengaluru <-> Mysuru (180 mins)
        Schedule s1 = ensureSchedule("BLR-MYS-01", "KA-01-F-1001", "driver1@transitflow.dev", LocalTime.of(7, 30), allDays, validFrom, validTo);
        ensureSchedule("MYS-BLR-05", "KA-01-F-1001", "driver1@transitflow.dev", LocalTime.of(11, 30), allDays, validFrom, validTo);

        ensureSchedule("BLR-MYS-01", "KA-01-F-1002", "driver2@transitflow.dev", LocalTime.of(14, 0), allDays, validFrom, validTo);
        ensureSchedule("MYS-BLR-05", "KA-01-F-1002", "driver2@transitflow.dev", LocalTime.of(18, 30), allDays, validFrom, validTo);

        ensureSchedule("MYS-BLR-05", "KA-01-F-1004", "driver4@transitflow.dev", LocalTime.of(6, 0), allDays, validFrom, validTo);
        ensureSchedule("BLR-MYS-01", "KA-01-F-1004", "driver4@transitflow.dev", LocalTime.of(21, 0), allDays, validFrom, validTo);

        // Bengaluru <-> Mangaluru (420 mins)
        ensureSchedule("BLR-MNG-02", "KA-01-F-1003", "driver3@transitflow.dev", LocalTime.of(21, 0), allDays, validFrom, validTo);
        ensureSchedule("BLR-MNG-02", "KA-01-F-1005", "driver5@transitflow.dev", LocalTime.of(8, 0), allDays, validFrom, validTo);
        ensureSchedule("MNG-BLR-06", "KA-01-F-1005", "driver5@transitflow.dev", LocalTime.of(22, 0), allDays, validFrom, validTo);

        // Bengaluru <-> Hubballi (450 mins)
        ensureSchedule("BLR-UBL-03", "KA-01-F-1006", "driver6@transitflow.dev", LocalTime.of(6, 30), allDays, validFrom, validTo);
        ensureSchedule("UBL-BLR-07", "KA-01-F-1006", "driver6@transitflow.dev", LocalTime.of(21, 30), allDays, validFrom, validTo);
        ensureSchedule("UBL-BLR-07", "KA-01-F-1007", "driver7@transitflow.dev", LocalTime.of(7, 0), allDays, validFrom, validTo);
        ensureSchedule("BLR-UBL-03", "KA-01-F-1007", "driver7@transitflow.dev", LocalTime.of(21, 0), allDays, validFrom, validTo);

        // Mysuru <-> Ooty (210 mins)
        ensureSchedule("MYS-OOT-04", "KA-01-F-1008", "driver8@transitflow.dev", LocalTime.of(7, 0), allDays, validFrom, validTo);
        ensureSchedule("OOT-MYS-08", "KA-01-F-1008", "driver8@transitflow.dev", LocalTime.of(12, 0), allDays, validFrom, validTo);
        ensureSchedule("MYS-OOT-04", "KA-01-F-1008", "driver8@transitflow.dev", LocalTime.of(17, 0), allDays, validFrom, validTo);
        ensureSchedule("OOT-MYS-08", "KA-01-F-1008", "driver8@transitflow.dev", LocalTime.of(21, 30), allDays, validFrom, validTo);

        // Bengaluru <-> Chennai (360 mins)
        ensureSchedule("BLR-MAA-09", "KA-01-F-1009", "driver9@transitflow.dev", LocalTime.of(7, 0), allDays, validFrom, validTo);
        ensureSchedule("MAA-BLR-10", "KA-01-F-1009", "driver9@transitflow.dev", LocalTime.of(15, 0), allDays, validFrom, validTo);
        ensureSchedule("MAA-BLR-10", "KA-01-F-1010", "driver10@transitflow.dev", LocalTime.of(8, 0), allDays, validFrom, validTo);
        ensureSchedule("BLR-MAA-09", "KA-01-F-1010", "driver10@transitflow.dev", LocalTime.of(22, 0), allDays, validFrom, validTo);

        // Ensure one active departed demo trip today for live tracking showcase if today has no departed trip yet
        LocalDate today = LocalDate.now();
        if (s1 != null && tripRepository.findByTripDateAndRouteId(today, s1.getRoute().getId()).isEmpty()) {
            LocalDateTime depDeparted = LocalDateTime.of(today, LocalTime.now().minusMinutes(45));
            LocalDateTime arrDeparted = depDeparted.plusMinutes(s1.getRoute().getEstDurationMinutes());
            Trip activeTrip = new Trip(s1, s1.getRoute(), s1.getDefaultBus(), s1.getDefaultDriver(), today, depDeparted, arrDeparted);
            activeTrip.changeStatus(TripStatus.BOARDING);
            activeTrip.changeStatus(TripStatus.DEPARTED);
            Trip savedTrip = tripRepository.save(activeTrip);

            List<TripSeat> seats = seatLayoutGenerator
                    .generateSeatNumbers(s1.getDefaultBus().getCapacity(), s1.getDefaultBus().getSeatsPerRow())
                    .stream()
                    .map(seatNum -> new TripSeat(savedTrip, seatNum))
                    .toList();
            tripSeatRepository.saveAll(seats);
            log.info("Seeded departed demo trip for live tracking.");
        }
    }

    private Schedule ensureSchedule(String routeCode,
                                    String busReg,
                                    String driverEmail,
                                    LocalTime departureTime,
                                    EnumSet<DayOfWeek> days,
                                    LocalDate validFrom,
                                    LocalDate validTo) {
        Route route = routeRepository.findByCode(routeCode).orElse(null);
        Bus bus = busRepository.findByRegistrationNumber(busReg).orElse(null);
        Driver driver = driverRepository.findByEmail(driverEmail).orElse(null);
        if (route == null || bus == null || driver == null) {
            return null;
        }

        List<Schedule> existingForRoute = scheduleRepository.findByRouteId(route.getId());
        for (Schedule existing : existingForRoute) {
            if (existing.getDepartureTime().equals(departureTime)) {
                return existing;
            }
        }

        Schedule created = scheduleRepository.save(
                new Schedule(route, bus, driver, departureTime, days, validFrom, validTo));
        log.info("Seeded Schedule: {} at {} ({})", routeCode, departureTime, busReg);
        return created;
    }
}
