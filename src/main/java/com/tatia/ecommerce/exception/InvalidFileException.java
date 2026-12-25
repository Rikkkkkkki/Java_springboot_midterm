package com.tatia.ecommerce.exception;

/** The uploaded file is missing, empty, too large, or of a type we do not accept. */
public class InvalidFileException extends LocalizedException {

    public InvalidFileException(String code, String logMessage, Object... arguments) {
        super(code, logMessage, arguments);
    }
}
