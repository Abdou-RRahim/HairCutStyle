
package com.haircutstyle.catalog.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record ServiceOfferingRequest(

        @NotBlank(message = "Le nom est obligatoire")
        String name,

        @NotBlank(message = "La description est obligatoire")
        String description,

        @NotBlank(message = "La catégorie est obligatoire")
        String category,

        @NotNull(message = "Le prix est obligatoire")
        @DecimalMin(value = "0.01",
                message = "Le prix doit être supérieur à zéro")
        BigDecimal price,

        @NotBlank(message = "La devise est obligatoire")
        String currency,

        @NotNull(message = "La durée est obligatoire")
        @Positive(message = "La durée doit être positive")
        Integer durationMinutes,

        Boolean active,

        String imageUrl
) {
}
