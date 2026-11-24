package com.transitflow.service.cancellation;

import com.transitflow.domain.enums.PaymentStatus;
import com.transitflow.domain.enums.RefundStatus;
import com.transitflow.domain.model.Refund;
import com.transitflow.event.RefundProcessedEvent;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.repository.PaymentRepository;
import com.transitflow.repository.RefundRepository;
import com.transitflow.service.report.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Service and scheduled background processor settling pending customer refunds per PRD §6.10.
 */
@Service
@Transactional
public class DefaultRefundService implements RefundService {

    private static final Logger log = LoggerFactory.getLogger(DefaultRefundService.class);

    private final RefundRepository refundRepository;
    private final PaymentRepository paymentRepository;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public DefaultRefundService(RefundRepository refundRepository,
                                PaymentRepository paymentRepository,
                                AuditService auditService,
                                ApplicationEventPublisher eventPublisher,
                                Clock clock) {
        this.refundRepository = refundRepository;
        this.paymentRepository = paymentRepository;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Override
    @Scheduled(fixedDelay = 120000)
    public int processPendingRefunds() {
        List<Refund> pendingRefunds = refundRepository.findByStatus(RefundStatus.PENDING);
        if (pendingRefunds.isEmpty()) {
            return 0;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        int processedCount = 0;

        for (Refund refund : pendingRefunds) {
            String gatewayRef = "SIM-REF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            refund.markProcessed(gatewayRef, now);
            refundRepository.save(refund);

            // Update associated original payment to REFUNDED
            paymentRepository.findFirstByBookingIdAndStatus(refund.getBooking().getId(), PaymentStatus.SUCCESS)
                    .ifPresent(payment -> {
                        payment.markRefunded();
                        paymentRepository.save(payment);
                        log.info("Original payment {} marked as REFUNDED for booking {}",
                                payment.getId(), refund.getBooking().getReference());
                    });

            auditService.record(null, "PROCESS_REFUND", "Refund", refund.getId(),
                    "Processed refund ₹" + refund.getAmount() + " (Ref: " + gatewayRef + ") for booking " + refund.getBooking().getReference());

            eventPublisher.publishEvent(new RefundProcessedEvent(
                    refund.getBooking().getPassenger().getId(),
                    refund.getBooking().getReference(),
                    refund.getAmount()
            ));

            log.info("Processed refund ID {} for booking {} (Amount: ₹{}, Ref: {})",
                    refund.getId(), refund.getBooking().getReference(), refund.getAmount(), gatewayRef);
            processedCount++;
        }

        return processedCount;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Refund> listRefundsForBooking(Long bookingId) {
        return refundRepository.findByBookingId(bookingId);
    }

    @Override
    @Transactional(readOnly = true)
    public Refund getRequiredRefund(Long id) {
        return refundRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Refund not found with ID: " + id));
    }
}
