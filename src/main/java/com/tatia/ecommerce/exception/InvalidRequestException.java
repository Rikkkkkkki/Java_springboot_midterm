package com.tatia.ecommerce.exception;

/** The request is well-formed but breaks a business rule (e.g. an illegal status change). */
public class InvalidRequestException extends LocalizedException {

    public InvalidRequestException(String code, String logMessage, Object... arguments) {
        super(code, logMessage, arguments);
    }
}
