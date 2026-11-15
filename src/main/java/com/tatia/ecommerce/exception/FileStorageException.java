package com.tatia.ecommerce.exception;

/** The server failed to read or write a file on disk. */
public class FileStorageException extends RuntimeException {

    public FileStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
