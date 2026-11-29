package com.haircutstyle.reservation.client;

import java.math.BigDecimal;

public record CatalogServiceResponse(
        Long id,
        String name,
        String description,
        String category,
        BigDecimal price,
        String currency,
        Integer durationMinutes,
        boolean active
) {
}