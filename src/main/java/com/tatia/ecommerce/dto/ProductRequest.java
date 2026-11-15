package com.tatia.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.Set;

@Schema(description = "Data used to create or update a product")
public record ProductRequest(

        @Schema(example = "Wireless Mouse")
        @NotBlank(message = "Product name is required")
        @Size(min = 2, max = 150, message = "Product name must be between 2 and 150 characters")
        String name,

        @Schema(example = "Ergonomic 2.4GHz wireless mouse")
        @Size(max = 2000, message = "Description must be at most 2000 characters")
        String description,

        @Schema(example = "29.99")
        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than 0")
        @Digits(integer = 10, fraction = 2, message = "Price can have at most 10 digits and 2 decimals")
        BigDecimal price,

        @Schema(example = "100")
        @NotNull(message = "Stock is required")
        @Min(value = 0, message = "Stock cannot be negative")
        Integer stock,

        @Schema(description = "IDs of existing categories", example = "[1]")
        Set<@NotNull(message = "Category id cannot be null") Long> categoryIds
) {
}
