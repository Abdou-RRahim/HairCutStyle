package com.haircutstyle.reservation.controller;

import com.haircutstyle.reservation.dto.AvailableSlotResponse;
import com.haircutstyle.reservation.service.ReservationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/availability")
public class AvailabilityController {

    private final ReservationService reservationService;

    public AvailabilityController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping("/slots")
    public List<AvailableSlotResponse> getAvailableSlots(
            @RequestParam Long serviceId,
            @RequestParam String stylistId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date) {
        return reservationService.getAvailableSlots(
                serviceId,
                stylistId,
                date
        );
    }
}
