package com.tatia.ecommerce.exception;

public class InsufficientStockException extends LocalizedException {

    public InsufficientStockException(String productName, int available, int requested) {
        super("error.order.insufficientStock",
                "Insufficient stock for product '" + productName + "': available " + available + ", requested " + requested,
                productName, String.valueOf(available), String.valueOf(requested));
    }
}
