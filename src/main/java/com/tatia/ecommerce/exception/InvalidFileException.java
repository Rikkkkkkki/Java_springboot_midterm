package com.tatia.ecommerce.exception;

/** The uploaded file is missing, empty, too large, or of a type we do not accept. */
public class InvalidFileException extends RuntimeException {

    public InvalidFileException(String message) {
        super(message);
    }
}
