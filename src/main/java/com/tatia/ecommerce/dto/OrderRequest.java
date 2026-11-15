package com.tatia.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Schema(description = "Data used to place an order")
public record OrderRequest(

        @Schema(example = "1")
        @NotNull(message = "User id is required")
        Long userId,

        @NotEmpty(message = "Order must contain at least one item")
        List<@Valid @NotNull(message = "Order item cannot be null") OrderItemRequest> items
) {
}
