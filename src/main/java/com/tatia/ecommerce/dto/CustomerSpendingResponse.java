package com.tatia.ecommerce.dto;

import java.math.BigDecimal;

/** Built directly by the JPQL constructor expression in OrderRepository. */
public record CustomerSpendingResponse(
        Long userId,
        String userName,
        String email,
        Long orderCount,
        BigDecimal totalSpent
) {
}
