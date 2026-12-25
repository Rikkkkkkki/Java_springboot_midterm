package com.tatia.ecommerce.exception;

public class DuplicateResourceException extends LocalizedException {

    public DuplicateResourceException(String code, String logMessage, Object... arguments) {
        super(code, logMessage, arguments);
    }
}
