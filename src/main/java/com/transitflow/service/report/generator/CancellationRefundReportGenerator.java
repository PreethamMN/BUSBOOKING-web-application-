package com.transitflow.service.report.generator;

import com.transitflow.domain.enums.RefundStatus;
import com.transitflow.domain.enums.ReportType;
import com.transitflow.domain.model.Cancellation;
import com.transitflow.domain.model.Refund;
import com.transitflow.dto.report.CancellationRefundRow;
import com.transitflow.repository.CancellationRepository;
import com.transitflow.repository.RefundRepository;
import com.transitflow.service.report.AbstractReportGenerator;
import com.transitflow.service.report.ReportFilter;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * Report generator compiling booking cancellations, reasons cited, and refund disbursement status.
 */
@Component
public class CancellationRefundReportGenerator extends AbstractReportGenerator<CancellationRefundRow> {

    private final CancellationRepository cancellationRepository;
    private final RefundRepository refundRepository;

    public CancellationRefundReportGenerator(CancellationRepository cancellationRepository,
                                            RefundRepository refundRepository) {
        this.cancellationRepository = cancellationRepository;
        this.refundRepository = refundRepository;
    }

    @Override
    public ReportType reportType() {
        return ReportType.CANCELLATION_REFUND;
    }

    @Override
    public String reportTitle() {
        return "Cancellations & Refund Audit";
    }

    @Override
    public String reportDescription() {
        return "Listing of passenger booking cancellations, reasons cited, and refund disbursement status.";
    }

    @Override
    public List<String> columns() {
        return List.of("Booking Reference", "Cancelled Date", "Reason", "Refund Amount (INR)", "Refund Status");
    }

    @Override
    public List<String> extractRowValues(CancellationRefundRow row) {
        return List.of(
                row.bookingReference(),
                row.cancelledDate().toString(),
                row.reason(),
                row.refundAmount().toPlainString(),
                row.refundStatus().name()
        );
    }

    @Override
    protected List<CancellationRefundRow> fetch(ReportFilter filter) {
        LocalDateTime start = filter.startDate() != null ? filter.startDate().atStartOfDay() : LocalDate.now().minusDays(30).atStartOfDay();
        LocalDateTime end = filter.endDate() != null ? filter.endDate().atTime(23, 59, 59) : LocalDate.now().atTime(23, 59, 59);

        List<Cancellation> cancellations = cancellationRepository.findByCancelledAtBetween(start, end);

        return cancellations.stream()
                .map(c -> {
                    String ref = c.getBooking().getReference();
                    LocalDate date = c.getCancelledAt().toLocalDate();
                    String reason = c.getReason() != null && !c.getReason().isBlank() ? c.getReason() : "Customer cancellation";

                    List<Refund> refunds = refundRepository.findByBookingId(c.getBooking().getId());
                    BigDecimal refundAmount = refunds.stream()
                            .map(Refund::getAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    RefundStatus status = refunds.isEmpty() ? RefundStatus.PENDING : refunds.get(0).getStatus();

                    return new CancellationRefundRow(ref, date, reason, refundAmount, status);
                })
                .sorted(Comparator.comparing(CancellationRefundRow::cancelledDate).reversed())
                .toList();
    }
}
