package com.haircutstyle.reservation.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record CreateReservationRequest(

        @NotBlank
        @Size(max = 100)
        String customerId,

        @NotNull
        @Positive
        Long serviceId,

        @NotBlank
        @Size(max = 100)
        String stylistId,

        @NotNull
        @Future
        LocalDateTime startTime
) {
}