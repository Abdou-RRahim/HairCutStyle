package com.haircutstyle.reservation.dto;

import java.time.LocalDateTime;

public record AvailableSlotResponse(
        String stylistId,
        LocalDateTime startTime,
        LocalDateTime endTime
) {
}
