package com.tatia.ecommerce.entity;

public enum OrderStatus {
    PENDING,
    PAID,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    /**
     * Stock is reserved from the moment an order is placed until it is shipped.
     * Cancelling or deleting an order in one of these states gives the stock back.
     */
    public boolean holdsReturnableStock() {
        return this == PENDING || this == PAID;
    }

    public boolean isFinal() {
        return this == DELIVERED || this == CANCELLED;
    }
}
