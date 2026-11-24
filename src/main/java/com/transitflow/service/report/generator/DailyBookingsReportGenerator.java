package com.transitflow.service.report.generator;

import com.transitflow.domain.enums.BookingStatus;
import com.transitflow.domain.enums.ReportType;
import com.transitflow.domain.model.Booking;
import com.transitflow.dto.report.DailyBookingRow;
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
 * Report generator compiling daily ticket bookings, seats reserved, and gross amounts.
 */
@Component
public class DailyBookingsReportGenerator extends AbstractReportGenerator<DailyBookingRow> {

    private final BookingRepository bookingRepository;

    public DailyBookingsReportGenerator(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    @Override
    public ReportType reportType() {
        return ReportType.DAILY_BOOKINGS;
    }

    @Override
    public String reportTitle() {
        return "Daily Bookings Summary";
    }

    @Override
    public String reportDescription() {
        return "Breakdown of confirmed booking volume, seats reserved, and gross revenue grouped by date.";
    }

    @Override
    public List<String> columns() {
        return List.of("Date", "Total Bookings", "Seats Reserved", "Gross Revenue (INR)");
    }

    @Override
    public List<String> extractRowValues(DailyBookingRow row) {
        return List.of(
                row.date().toString(),
                String.valueOf(row.totalBookings()),
                String.valueOf(row.totalSeats()),
                row.grossAmount().toPlainString()
        );
    }

    @Override
    protected List<DailyBookingRow> fetch(ReportFilter filter) {
        LocalDateTime start = filter.startDate() != null ? filter.startDate().atStartOfDay() : LocalDate.now().minusDays(30).atStartOfDay();
        LocalDateTime end = filter.endDate() != null ? filter.endDate().atTime(23, 59, 59) : LocalDate.now().atTime(23, 59, 59);

        List<Booking> bookings = bookingRepository.findByStatusAndCreatedAtBetween(BookingStatus.CONFIRMED, start, end);

        Map<LocalDate, List<Booking>> grouped = bookings.stream()
                .collect(Collectors.groupingBy(b -> b.getCreatedAt().toLocalDate()));

        return grouped.entrySet().stream()
                .map(entry -> {
                    LocalDate date = entry.getKey();
                    List<Booking> list = entry.getValue();
                    long totalBookings = list.size();
                    long totalSeats = list.stream().mapToInt(b -> b.getBookingSeats().size()).sum();
                    BigDecimal gross = list.stream().map(Booking::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new DailyBookingRow(date, totalBookings, totalSeats, gross);
                })
                .sorted(Comparator.comparing(DailyBookingRow::date).reversed())
                .toList();
    }
}
