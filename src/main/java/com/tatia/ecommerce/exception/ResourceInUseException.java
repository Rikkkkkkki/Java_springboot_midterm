package com.tatia.ecommerce.exception;

/** Thrown when deleting a record that other records still depend on. */
public class ResourceInUseException extends RuntimeException {

    public ResourceInUseException(String message) {
        super(message);
    }
}
