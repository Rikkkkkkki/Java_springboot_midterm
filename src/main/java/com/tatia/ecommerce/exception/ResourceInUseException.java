package com.tatia.ecommerce.exception;

/** Thrown when deleting a record that other records still depend on. */
public class ResourceInUseException extends LocalizedException {

    public ResourceInUseException(String code, String logMessage, Object... arguments) {
        super(code, logMessage, arguments);
    }
}
