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
        @NotBlank(message = "{validation.product.name.required}")
        @Size(min = 2, max = 150, message = "{validation.product.name.size}")
        String name,

        @Schema(example = "Ergonomic 2.4GHz wireless mouse")
        @Size(max = 2000, message = "{validation.product.description.size}")
        String description,

        @Schema(example = "29.99")
        @NotNull(message = "{validation.product.price.required}")
        @DecimalMin(value = "0.01", message = "{validation.product.price.min}")
        @Digits(integer = 10, fraction = 2, message = "{validation.product.price.digits}")
        BigDecimal price,

        @Schema(example = "100")
        @NotNull(message = "{validation.product.stock.required}")
        @Min(value = 0, message = "{validation.product.stock.min}")
        Integer stock,

        @Schema(description = "IDs of existing categories", example = "[1]")
        Set<@NotNull(message = "{validation.product.categoryId.notNull}") Long> categoryIds
) {
}
