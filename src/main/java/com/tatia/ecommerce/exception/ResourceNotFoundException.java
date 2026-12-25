package com.tatia.ecommerce.exception;

import org.springframework.context.support.DefaultMessageSourceResolvable;

public class ResourceNotFoundException extends LocalizedException {

    /** @param resourceName entity name such as "Product"; its translation is looked up as resource.product */
    public ResourceNotFoundException(String resourceName, Long id) {
        super("error.resource.notFound", resourceName + " with id " + id + " was not found",
                new DefaultMessageSourceResolvable("resource." + resourceName.toLowerCase()), String.valueOf(id));
    }

    public ResourceNotFoundException(String code, String logMessage, Object... arguments) {
        super(code, logMessage, arguments);
    }
}
