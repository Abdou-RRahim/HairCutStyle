package com.haircutstyle.reservation.controller;

import com.haircutstyle.reservation.dto.ReservationResponse;
import com.haircutstyle.reservation.service.ReservationService;
import com.haircutstyle.reservation.dto.CreateReservationRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping("/{reservationId}")
    public ReservationResponse getById(
            @PathVariable String reservationId) {
        return reservationService.getById(reservationId);
    }

    @GetMapping("/customer/{customerId}")
    public List<ReservationResponse> getByCustomer(
            @PathVariable String customerId) {
        return reservationService.getByCustomerId(customerId);
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse create(
        @Valid @RequestBody CreateReservationRequest request,
        @RequestHeader("Idempotency-Key") String idempotencyKey) {
       return reservationService.create(request, idempotencyKey);
}
}