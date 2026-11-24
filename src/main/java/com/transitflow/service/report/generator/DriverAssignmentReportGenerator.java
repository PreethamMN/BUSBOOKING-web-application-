package com.transitflow.service.report.generator;

import com.transitflow.domain.enums.ReportType;
import com.transitflow.domain.enums.TripStatus;
import com.transitflow.domain.model.Driver;
import com.transitflow.domain.model.Trip;
import com.transitflow.dto.report.DriverAssignmentRow;
import com.transitflow.repository.TripRepository;
import com.transitflow.service.report.AbstractReportGenerator;
import com.transitflow.service.report.ReportFilter;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Report generator compiling driver trip assignments, completed journeys, and duty statistics.
 */
@Component
public class DriverAssignmentReportGenerator extends AbstractReportGenerator<DriverAssignmentRow> {

    private final TripRepository tripRepository;

    public DriverAssignmentReportGenerator(TripRepository tripRepository) {
        this.tripRepository = tripRepository;
    }

    @Override
    public ReportType reportType() {
        return ReportType.DRIVER_ASSIGNMENT;
    }

    @Override
    public String reportTitle() {
        return "Driver Duty & Assignment Report";
    }

    @Override
    public String reportDescription() {
        return "Audit of trip assignments, completed journeys, and operational duty per driver.";
    }

    @Override
    public List<String> columns() {
        return List.of("Driver Name", "Licence Number", "Assigned Trips", "Completed Trips");
    }

    @Override
    public List<String> extractRowValues(DriverAssignmentRow row) {
        return List.of(
                row.driverName(),
                row.licenceNumber(),
                String.valueOf(row.totalTripsAssigned()),
                String.valueOf(row.completedTrips())
        );
    }

    @Override
    protected List<DriverAssignmentRow> fetch(ReportFilter filter) {
        LocalDateTime start = filter.startDate() != null ? filter.startDate().atStartOfDay() : LocalDate.now().minusDays(30).atStartOfDay();
        LocalDateTime end = filter.endDate() != null ? filter.endDate().atTime(23, 59, 59) : LocalDate.now().atTime(23, 59, 59);

        List<Trip> trips = tripRepository.findByDepartureAtBetween(start, end);

        Map<Driver, List<Trip>> grouped = trips.stream()
                .collect(Collectors.groupingBy(Trip::getDriver));

        return grouped.entrySet().stream()
                .map(entry -> {
                    Driver driver = entry.getKey();
                    List<Trip> list = entry.getValue();
                    long assigned = list.size();
                    long completed = list.stream().filter(t -> t.getStatus() == TripStatus.COMPLETED).count();
                    return new DriverAssignmentRow(
                            driver.getFullName(),
                            driver.getLicenceNumber(),
                            assigned,
                            completed
                    );
                })
                .sorted(Comparator.comparing(DriverAssignmentRow::totalTripsAssigned).reversed())
                .toList();
    }
}
