package com.tatia.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "A product and quantity to order. The price is always taken from the database.")
public record OrderItemRequest(

        @Schema(example = "1")
        @NotNull(message = "{validation.orderItem.productId.required}")
        Long productId,

        @Schema(example = "2")
        @NotNull(message = "{validation.orderItem.quantity.required}")
        @Min(value = 1, message = "{validation.orderItem.quantity.min}")
        @Max(value = 1000, message = "{validation.orderItem.quantity.max}")
        Integer quantity
) {
}
