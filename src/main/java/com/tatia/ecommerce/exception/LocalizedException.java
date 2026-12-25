package com.tatia.ecommerce.exception;

import org.springframework.context.MessageSourceResolvable;

/**
 * Base class for business exceptions whose client-facing text comes from messages*.properties.
 * {@link #getMessage()} stays in English for the log file; the response text is resolved from
 * {@link #getCodes()} and {@link #getArguments()} in the language of the request.
 */
public abstract class LocalizedException extends RuntimeException implements MessageSourceResolvable {

    private final String code;
    private final Object[] arguments;

    protected LocalizedException(String code, String logMessage, Object... arguments) {
        this(code, logMessage, null, arguments);
    }

    protected LocalizedException(String code, String logMessage, Throwable cause, Object... arguments) {
        super(logMessage, cause);
        this.code = code;
        this.arguments = arguments;
    }

    @Override
    public String[] getCodes() {
        return new String[]{code};
    }

    @Override
    public Object[] getArguments() {
        return arguments;
    }

    @Override
    public String getDefaultMessage() {
        return getMessage();
    }
}
