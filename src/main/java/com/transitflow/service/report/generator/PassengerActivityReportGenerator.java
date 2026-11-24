package com.transitflow.service.report.generator;

import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.enums.ReportType;
import com.transitflow.domain.model.Booking;
import com.transitflow.domain.model.Passenger;
import com.transitflow.dto.report.PassengerActivityRow;
import com.transitflow.repository.BookingRepository;
import com.transitflow.service.report.AbstractReportGenerator;
import com.transitflow.service.report.ReportFilter;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Report generator compiling passenger booking engagement, travel frequency, and lifetime spend.
 */
@Component
public class PassengerActivityReportGenerator extends AbstractReportGenerator<PassengerActivityRow> {

    private final BookingRepository bookingRepository;

    public PassengerActivityReportGenerator(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    @Override
    public ReportType reportType() {
        return ReportType.PASSENGER_ACTIVITY;
    }

    @Override
    public String reportTitle() {
        return "Passenger Activity & Lifetime Value";
    }

    @Override
    public String reportDescription() {
        return "Customer travel frequency, booking volumes, and total ticket expenditure.";
    }

    @Override
    public List<String> columns() {
        return List.of("Passenger ID", "Passenger Name", "Email Address", "Total Bookings", "Total Spent (INR)");
    }

    @Override
    public List<String> extractRowValues(PassengerActivityRow row) {
        return List.of(
                String.valueOf(row.passengerId()),
                row.passengerName(),
                row.email(),
                String.valueOf(row.totalBookings()),
                row.totalSpent().toPlainString()
        );
    }

    @Override
    protected List<PassengerActivityRow> fetch(ReportFilter filter) {
        LocalDateTime start = filter.startDate() != null ? filter.startDate().atStartOfDay() : LocalDate.now().minusYears(1).atStartOfDay();
        LocalDateTime end = filter.endDate() != null ? filter.endDate().atTime(23, 59, 59) : LocalDate.now().atTime(23, 59, 59);

        List<Booking> bookings = bookingRepository.findByStatusAndCreatedAtBetween(BookingStatus.CONFIRMED, start, end);

        Map<Passenger, List<Booking>> grouped = bookings.stream()
                .collect(Collectors.groupingBy(Booking::getPassenger));

        return grouped.entrySet().stream()
                .map(entry -> {
                    Passenger passenger = entry.getKey();
                    List<Booking> list = entry.getValue();
                    long count = list.size();
                    BigDecimal totalSpent = list.stream().map(Booking::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new PassengerActivityRow(
                            passenger.getId(),
                            passenger.getFullName(),
                            passenger.getEmail(),
                            count,
                            totalSpent
                    );
                })
                .sorted(Comparator.comparing(PassengerActivityRow::totalSpent).reversed())
                .toList();
    }
}
