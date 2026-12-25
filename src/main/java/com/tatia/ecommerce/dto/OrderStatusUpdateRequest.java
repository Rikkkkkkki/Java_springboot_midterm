package com.tatia.ecommerce.dto;

import com.tatia.ecommerce.entity.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record OrderStatusUpdateRequest(

        @Schema(example = "PAID")
        @NotNull(message = "{validation.order.status.required}")
        OrderStatus status
) {
}
