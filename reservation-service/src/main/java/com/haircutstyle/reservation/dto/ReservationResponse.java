package com.haircutstyle.reservation.dto;

import com.haircutstyle.reservation.model.ReservationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReservationResponse(
        String id,
        String customerId,
        Long serviceId,
        String stylistId,
        LocalDateTime startTime,
        LocalDateTime endTime,
        BigDecimal amount,
        String currency,
        ReservationStatus status,
        String holdId,
        String paymentId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}