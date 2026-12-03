package com.haircutstyle.api_gateway.fallback;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class GatewayFallbackController {

    @RequestMapping("/fallback/reservation")
    public ResponseEntity<Map<String, String>> reservationUnavailable() {
        Map<String, String> body = Map.of(
                "service", "reservation-service",
                "error", "Le service de réservation est temporairement indisponible."
        );

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(body);
    }
}
