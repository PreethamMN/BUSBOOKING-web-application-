package com.transitflow.service.report.generator;

import com.transitflow.domain.enums.ReportType;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.Bus;
import com.transitflow.domain.model.Trip;
import com.transitflow.dto.report.BusUtilizationRow;
import com.transitflow.repository.TripRepository;
import com.transitflow.service.report.AbstractReportGenerator;
import com.transitflow.service.report.ReportFilter;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Report generator compiling fleet bus scheduled transit hours and operational utilization.
 */
@Component
public class BusUtilizationReportGenerator extends AbstractReportGenerator<BusUtilizationRow> {

    private final TripRepository tripRepository;

    public BusUtilizationReportGenerator(TripRepository tripRepository) {
        this.tripRepository = tripRepository;
    }

    @Override
    public ReportType reportType() {
        return ReportType.BUS_UTILIZATION;
    }

    @Override
    public String reportTitle() {
        return "Bus Fleet Utilization";
    }

    @Override
    public String reportDescription() {
        return "Scheduled transit hours and capacity utilization per bus across operations.";
    }

    @Override
    public List<String> columns() {
        return List.of("Bus Registration", "Category", "Trips Operated", "Scheduled Hours", "Utilization %");
    }

    @Override
    public List<String> extractRowValues(BusUtilizationRow row) {
        return List.of(
                row.registrationNumber(),
                row.category().name(),
                String.valueOf(row.totalTrips()),
                String.format("%.1f", row.scheduledHours()),
                String.format("%.1f%%", row.utilizationPercentage())
        );
    }

    @Override
    protected List<BusUtilizationRow> fetch(ReportFilter filter) {
        LocalDate startDate = filter.startDate() != null ? filter.startDate() : LocalDate.now().minusDays(30);
        LocalDate endDate = filter.endDate() != null ? filter.endDate() : LocalDate.now();

        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59);

        List<Trip> trips = tripRepository.findByDepartureAtBetween(start, end).stream()
                .filter(t -> t.getStatus() != TripStatus.CANCELLED)
                .toList();

        long days = Math.max(1, ChronoUnit.DAYS.between(startDate, endDate) + 1);
        double availableHoursPerBus = days * 14.0; // standard 14-hour daily operational window

        Map<Bus, List<Trip>> grouped = trips.stream()
                .collect(Collectors.groupingBy(Trip::getBus));

        return grouped.entrySet().stream()
                .map(entry -> {
                    Bus bus = entry.getKey();
                    List<Trip> list = entry.getValue();
                    long totalTrips = list.size();
                    double scheduledHours = list.stream()
                            .mapToDouble(t -> t.getRoute().getEstDurationMinutes() / 60.0)
                            .sum();
                    double utilization = Math.min(100.0, (scheduledHours / availableHoursPerBus) * 100.0);
                    double roundedUtil = Math.round(utilization * 10.0) / 10.0;
                    double roundedHours = Math.round(scheduledHours * 10.0) / 10.0;
                    return new BusUtilizationRow(
                            bus.getRegistrationNumber(),
                            bus.getCategory(),
                            totalTrips,
                            roundedHours,
                            roundedUtil
                    );
                })
                .sorted(Comparator.comparing(BusUtilizationRow::scheduledHours).reversed())
                .toList();
    }
}
