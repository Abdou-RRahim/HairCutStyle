
package com.haircutstyle.catalog.dto;

import java.math.BigDecimal;

public record ServiceOfferingResponse(
        Long id,
        String name,
        String description,
        String category,
        BigDecimal price,
        String currency,
        Integer durationMinutes,
        boolean active,
        String imageUrl
) {
}
