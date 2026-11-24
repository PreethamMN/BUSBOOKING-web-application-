package com.transitflow.service.cancellation;

import com.transitflow.domain.model.Booking;

import java.time.LocalDateTime;

/**
 * Strategy pattern interface for computing cancellation eligibility, refund amounts, and fee deductions.
 * Demonstrates OOP: Strategy Pattern per PRD §6.10 and §9.2.
 */
public interface CancellationPolicy {

    CancellationQuote quote(Booking booking, LocalDateTime now);
}
