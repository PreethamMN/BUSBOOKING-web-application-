package com.transitflow.service.report.generator;

import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.enums.ReportType;
import com.transitflow.domain.model.Booking;
import com.transitflow.dto.report.MonthlyBookingRow;
import com.transitflow.repository.BookingRepository;
import com.transitflow.service.report.AbstractReportGenerator;
import com.transitflow.service.report.ReportFilter;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Report generator compiling monthly ticket bookings, volume, and revenue.
 */
@Component
public class MonthlyBookingsReportGenerator extends AbstractReportGenerator<MonthlyBookingRow> {

    private final BookingRepository bookingRepository;

    public MonthlyBookingsReportGenerator(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    @Override
    public ReportType reportType() {
        return ReportType.MONTHLY_BOOKINGS;
    }

    @Override
    public String reportTitle() {
        return "Monthly Bookings Summary";
    }

    @Override
    public String reportDescription() {
        return "Monthly aggregate of passenger ticket reservations, seat volume, and gross revenue.";
    }

    @Override
    public List<String> columns() {
        return List.of("Month", "Total Bookings", "Seats Reserved", "Gross Revenue (INR)");
    }

    @Override
    public List<String> extractRowValues(MonthlyBookingRow row) {
        return List.of(
                row.yearMonth(),
                String.valueOf(row.totalBookings()),
                String.valueOf(row.totalSeats()),
                row.grossAmount().toPlainString()
        );
    }

    @Override
    protected List<MonthlyBookingRow> fetch(ReportFilter filter) {
        LocalDateTime start = filter.startDate() != null ? filter.startDate().atStartOfDay() : LocalDate.now().minusMonths(12).atStartOfDay();
        LocalDateTime end = filter.endDate() != null ? filter.endDate().atTime(23, 59, 59) : LocalDate.now().atTime(23, 59, 59);

        List<Booking> bookings = bookingRepository.findByStatusAndCreatedAtBetween(BookingStatus.CONFIRMED, start, end);

        Map<String, List<Booking>> grouped = bookings.stream()
                .collect(Collectors.groupingBy(b -> YearMonth.from(b.getCreatedAt()).toString()));

        return grouped.entrySet().stream()
                .map(entry -> {
                    String month = entry.getKey();
                    List<Booking> list = entry.getValue();
                    long totalBookings = list.size();
                    long totalSeats = list.stream().mapToInt(b -> b.getBookingSeats().size()).sum();
                    BigDecimal gross = list.stream().map(Booking::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new MonthlyBookingRow(month, totalBookings, totalSeats, gross);
                })
                .sorted(Comparator.comparing(MonthlyBookingRow::yearMonth).reversed())
                .toList();
    }
}
