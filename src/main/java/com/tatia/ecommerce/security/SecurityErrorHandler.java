package com.tatia.ecommerce.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tatia.ecommerce.dto.ApiError;
import com.tatia.ecommerce.i18n.Messages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;

import java.io.IOException;
import java.util.Locale;

/**
 * Writes 401/403 responses in the same {@link ApiError} format as the global exception handler.
 * Security errors happen in the filter chain, before any controller, so @RestControllerAdvice never sees them.
 * For the same reason the locale is resolved here explicitly instead of through LocaleContextHolder.
 */
@Slf4j
@Component
public class SecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;
    private final Messages messages;
    private final LocaleResolver localeResolver;

    public SecurityErrorHandler(ObjectMapper objectMapper, Messages messages, LocaleResolver localeResolver) {
        this.objectMapper = objectMapper;
        this.messages = messages;
        this.localeResolver = localeResolver;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException ex) throws IOException {
        log.warn("Unauthenticated access to {} {} from {}: {}", request.getMethod(), request.getRequestURI(),
                request.getRemoteAddr(), ex.getMessage());
        write(response, request, HttpStatus.UNAUTHORIZED, "error.security.unauthorized");
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException ex) throws IOException {
        String user = request.getUserPrincipal() != null ? request.getUserPrincipal().getName() : "anonymous";
        log.warn("Access denied for user={} to {} {}", user, request.getMethod(), request.getRequestURI());
        write(response, request, HttpStatus.FORBIDDEN, "error.security.forbidden");
    }

    private void write(HttpServletResponse response, HttpServletRequest request, HttpStatus status,
                       String messageCode) throws IOException {
        Locale locale = localeResolver.resolveLocale(request);
        ApiError body = ApiError.of(status.value(), messages.get(locale, "error.title." + status.value()),
                messages.get(locale, messageCode), request.getRequestURI());
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
