package com.transitflow.service.cancellation;

import com.transitflow.domain.model.Refund;

import java.util.List;

public interface RefundService {

    int processPendingRefunds();

    List<Refund> listRefundsForBooking(Long bookingId);

    Refund getRequiredRefund(Long id);
}
