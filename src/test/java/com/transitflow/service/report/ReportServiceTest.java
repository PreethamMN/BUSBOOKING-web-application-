package com.transitflow.service.report;

import com.transitflow.domain.enums.ReportType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ReportService Registry and Dispatch Tests")
class ReportServiceTest {

    private record DummyRow(String id, String name) {}

    private static class DummyGenerator extends AbstractReportGenerator<DummyRow> {
        @Override
        public ReportType reportType() {
            return ReportType.DAILY_BOOKINGS;
        }

        @Override
        public String reportTitle() {
            return "Dummy Daily Bookings";
        }

        @Override
        public String reportDescription() {
            return "Test report description";
        }

        @Override
        public List<String> columns() {
            return List.of("ID", "Name");
        }

        @Override
        protected List<DummyRow> fetch(ReportFilter filter) {
            return List.of(new DummyRow("1", "Row1"), new DummyRow("2", "Row2"));
        }

        @Override
        public List<String> extractRowValues(DummyRow row) {
            return List.of(row.id(), row.name());
        }
    }

    private DefaultReportService reportService;

    @BeforeEach
    void setUp() {
        reportService = new DefaultReportService(List.of(new DummyGenerator()));
    }

    @Test
    @DisplayName("Should successfully dispatch generateReport to registered generator")
    void shouldGenerateReport() {
        ReportFilter filter = new ReportFilter(LocalDate.now().minusDays(7), LocalDate.now());
        ReportResult<?> result = reportService.generateReport(ReportType.DAILY_BOOKINGS, filter);

        assertNotNull(result);
        assertEquals("Dummy Daily Bookings", result.title());
        assertEquals(2, result.rows().size());
        assertEquals(List.of("ID", "Name"), result.headers());
        assertEquals(List.of("1", "Row1"), result.stringRows().get(0));
    }

    @Test
    @DisplayName("Should successfully export CSV")
    void shouldExportCsv() {
        ReportFilter filter = new ReportFilter(LocalDate.now().minusDays(7), LocalDate.now());
        String csv = reportService.exportCsv(ReportType.DAILY_BOOKINGS, filter);

        assertNotNull(csv);
        assertTrue(csv.startsWith("ID,Name\r\n"));
        assertTrue(csv.contains("1,Row1\r\n"));
        assertTrue(csv.contains("2,Row2\r\n"));
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException for unregistered report type")
    void shouldThrowForMissingGenerator() {
        ReportFilter filter = new ReportFilter(LocalDate.now().minusDays(7), LocalDate.now());
        assertThrows(IllegalArgumentException.class, () ->
                reportService.generateReport(ReportType.REVENUE, filter));
    }
}
