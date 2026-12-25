package com.tatia.ecommerce.exception;

/** The server failed to read or write a file on disk. */
public class FileStorageException extends LocalizedException {

    public FileStorageException(String code, String logMessage, Throwable cause) {
        super(code, logMessage, cause);
    }
}
