package com.transitflow.service.report.generator;

import com.transitflow.domain.enums.PaymentStatus;
import com.transitflow.domain.enums.RefundStatus;
import com.transitflow.domain.enums.ReportType;
import com.transitflow.domain.model.Payment;
import com.transitflow.domain.model.Refund;
import com.transitflow.dto.report.RevenueRow;
import com.transitflow.repository.PaymentRepository;
import com.transitflow.repository.RefundRepository;
import com.transitflow.service.report.AbstractReportGenerator;
import com.transitflow.service.report.ReportFilter;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Report generator compiling daily gross revenue, processed refunds, and net revenue.
 */
@Component
public class RevenueReportGenerator extends AbstractReportGenerator<RevenueRow> {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;

    public RevenueReportGenerator(PaymentRepository paymentRepository,
                                  RefundRepository refundRepository) {
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
    }

    @Override
    public ReportType reportType() {
        return ReportType.REVENUE;
    }

    @Override
    public String reportTitle() {
        return "Revenue & Refund Analysis";
    }

    @Override
    public String reportDescription() {
        return "Financial audit of gross payments received, customer refunds issued, and net revenue.";
    }

    @Override
    public List<String> columns() {
        return List.of("Date", "Gross Revenue (INR)", "Refunds Issued (INR)", "Net Revenue (INR)");
    }

    @Override
    public List<String> extractRowValues(RevenueRow row) {
        return List.of(
                row.date().toString(),
                row.grossRevenue().toPlainString(),
                row.refundAmount().toPlainString(),
                row.netRevenue().toPlainString()
        );
    }

    @Override
    protected List<RevenueRow> fetch(ReportFilter filter) {
        LocalDateTime start = filter.startDate() != null ? filter.startDate().atStartOfDay() : LocalDate.now().minusDays(30).atStartOfDay();
        LocalDateTime end = filter.endDate() != null ? filter.endDate().atTime(23, 59, 59) : LocalDate.now().atTime(23, 59, 59);

        List<Payment> payments = paymentRepository.findByStatusAndPaidAtBetween(PaymentStatus.SUCCESS, start, end);
        List<Refund> refunds = refundRepository.findByStatusAndProcessedAtBetween(RefundStatus.PROCESSED, start, end);

        Map<LocalDate, BigDecimal> grossMap = payments.stream()
                .filter(p -> p.getPaidAt() != null)
                .collect(Collectors.groupingBy(
                        p -> p.getPaidAt().toLocalDate(),
                        Collectors.reducing(BigDecimal.ZERO, Payment::getAmount, BigDecimal::add)
                ));

        Map<LocalDate, BigDecimal> refundMap = refunds.stream()
                .filter(r -> r.getProcessedAt() != null)
                .collect(Collectors.groupingBy(
                        r -> r.getProcessedAt().toLocalDate(),
                        Collectors.reducing(BigDecimal.ZERO, Refund::getAmount, BigDecimal::add)
                ));

        Set<LocalDate> allDates = new TreeSet<>(Comparator.reverseOrder());
        allDates.addAll(grossMap.keySet());
        allDates.addAll(refundMap.keySet());

        return allDates.stream()
                .map(date -> {
                    BigDecimal gross = grossMap.getOrDefault(date, BigDecimal.ZERO);
                    BigDecimal ref = refundMap.getOrDefault(date, BigDecimal.ZERO);
                    BigDecimal net = gross.subtract(ref);
                    return new RevenueRow(date, gross, ref, net);
                })
                .toList();
    }
}
