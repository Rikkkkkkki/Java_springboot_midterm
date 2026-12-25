package com.tatia.ecommerce.exception;

import com.tatia.ecommerce.dto.ApiError;
import com.tatia.ecommerce.i18n.Messages;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Turns exceptions into {@link ApiError} JSON in the language of the request.
 * Client errors (4xx) are logged as WARN without a stack trace, server errors (5xx) as ERROR with one.
 * Rejected values are never logged, because they may contain passwords.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private final Messages messages;

    public GlobalExceptionHandler(Messages messages) {
        this.messages = messages;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return validationError("error.validation.fields", fieldErrors, request);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiError> handleParameterValidation(HandlerMethodValidationException ex,
                                                              HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(result -> fieldErrors.putIfAbsent(
                result.getMethodParameter().getParameterName(),
                result.getResolvableErrors().getFirst().getDefaultMessage()));
        return validationError("error.validation.parameters", fieldErrors, request);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return localized(HttpStatus.NOT_FOUND, ex, request);
    }

    @ExceptionHandler({DuplicateResourceException.class, InsufficientStockException.class,
            ResourceInUseException.class})
    public ResponseEntity<ApiError> handleConflict(LocalizedException ex, HttpServletRequest request) {
        return localized(HttpStatus.CONFLICT, ex, request);
    }

    @ExceptionHandler({InvalidRequestException.class, InvalidFileException.class})
    public ResponseEntity<ApiError> handleBadRequest(LocalizedException ex, HttpServletRequest request) {
        return localized(HttpStatus.BAD_REQUEST, ex, request);
    }

    @ExceptionHandler(FileStorageException.class)
    public ResponseEntity<ApiError> handleFileStorage(FileStorageException ex, HttpServletRequest request) {
        log.error("File storage failure on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, messages.get(ex), request);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiError> handleMissingFile(MissingServletRequestPartException ex, HttpServletRequest request) {
        return clientError(HttpStatus.BAD_REQUEST, ex, request, "error.file.missingPart", ex.getRequestPartName());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> handleMaxUploadSize(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        return clientError(HttpStatus.PAYLOAD_TOO_LARGE, ex, request, "error.file.maxUploadSize");
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ApiError> handleMultipart(MultipartException ex, HttpServletRequest request) {
        return clientError(HttpStatus.BAD_REQUEST, ex, request, "error.file.multipart");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return clientError(HttpStatus.BAD_REQUEST, ex, request, "error.request.malformedJson");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return clientError(HttpStatus.BAD_REQUEST, ex, request, "error.request.typeMismatch",
                ex.getName(), String.valueOf(ex.getValue()));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> handleMissingParameter(MissingServletRequestParameterException ex,
                                                           HttpServletRequest request) {
        return clientError(HttpStatus.BAD_REQUEST, ex, request, "error.request.missingParameter", ex.getParameterName());
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<ApiError> handleInvalidSortProperty(PropertyReferenceException ex, HttpServletRequest request) {
        return clientError(HttpStatus.BAD_REQUEST, ex, request, "error.request.invalidSort", ex.getPropertyName());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Data integrity violation on {} {}: {}", request.getMethod(), request.getRequestURI(),
                ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, messages.get("error.data.conflict"), request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        return clientError(HttpStatus.NOT_FOUND, ex, request, "error.request.noResource", request.getRequestURI());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return clientError(HttpStatus.FORBIDDEN, ex, request, "error.security.forbidden");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
        // Standard Spring MVC errors (unsupported media type, wrong HTTP method, unknown URL, ...) carry their own status.
        // Their detail text is translated through "problemDetail.<exception class>" keys in messages*.properties.
        if (ex instanceof ErrorResponse errorResponse) {
            HttpStatusCode status = errorResponse.getStatusCode();
            String message = errorResponse.updateAndGetBody(messages.source(), LocaleContextHolder.getLocale()).getDetail();
            log.warn("{} {} -> {}: {}", request.getMethod(), request.getRequestURI(), status.value(), ex.getMessage());
            return build(HttpStatus.valueOf(status.value()), message, request);
        }
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, messages.get("error.unexpected"), request);
    }

    private ResponseEntity<ApiError> localized(HttpStatus status, LocalizedException ex, HttpServletRequest request) {
        log.warn("{} {} -> {}: {}", request.getMethod(), request.getRequestURI(), status.value(), ex.getMessage());
        return build(status, messages.get(ex), request);
    }

    private ResponseEntity<ApiError> clientError(HttpStatus status, Exception ex, HttpServletRequest request,
                                                 String code, Object... args) {
        log.warn("{} {} -> {}: {}", request.getMethod(), request.getRequestURI(), status.value(), ex.getMessage());
        return build(status, messages.get(code, args), request);
    }

    private ResponseEntity<ApiError> validationError(String code, Map<String, String> fieldErrors,
                                                     HttpServletRequest request) {
        log.warn("{} {} -> 400: validation failed for fields {}", request.getMethod(), request.getRequestURI(),
                fieldErrors.keySet());
        ApiError body = ApiError.withFieldErrors(HttpStatus.BAD_REQUEST.value(),
                messages.get("error.title.validation"), messages.get(code), request.getRequestURI(), fieldErrors);
        return ResponseEntity.badRequest().body(body);
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String message, HttpServletRequest request) {
        String title = messages.getOrDefault("error.title." + status.value(), status.getReasonPhrase());
        ApiError body = ApiError.of(status.value(), title, message, request.getRequestURI());
        return ResponseEntity.status(status).body(body);
    }
}
