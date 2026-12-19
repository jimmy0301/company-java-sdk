package com.company.sdk.web;

import com.company.sdk.core.ErrorResponse;
import com.company.sdk.core.ForbiddenException;
import com.company.sdk.core.SdkException;
import com.company.sdk.core.UnauthorizedException;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

/**
 * Turns every exception into one {@link ErrorResponse} body. Only {@link SdkException#userMessage()} reaches the
 * client; technical messages, causes and downstream response bodies stay in the logs.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // Matched by class name so sdk-web does not depend on Spring Security.
    private static final String ACCESS_DENIED = "org.springframework.security.access.AccessDeniedException";
    private static final String AUTHENTICATION = "org.springframework.security.core.AuthenticationException";

    private final ExceptionStatusMapper statusMapper;
    private final String traceIdKey;

    public GlobalExceptionHandler() {
        this(new DefaultExceptionStatusMapper(), "traceId");
    }

    public GlobalExceptionHandler(ExceptionStatusMapper statusMapper, String traceIdKey) {
        this.statusMapper = Objects.requireNonNull(statusMapper, "statusMapper");
        this.traceIdKey = traceIdKey;
    }

    @ExceptionHandler(SdkException.class)
    public ResponseEntity<ErrorResponse> handleSdk(SdkException e) {
        int status = statusMapper.resolve(e);
        if (status >= 500) {
            log.error("{} -> HTTP {}: {}", e.errorCode().code(), status, e.getMessage(), e);
        } else {
            log.warn("{} -> HTTP {}: {}", e.errorCode().code(), status, e.getMessage());
        }
        return respond(status, e.errorCode().code(), e.userMessage(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleInvalidBody(MethodArgumentNotValidException e) {
        List<ErrorResponse.Detail> details = e.getBindingResult().getAllErrors().stream()
                .map(GlobalExceptionHandler::detail)
                .toList();
        return validationFailed(details);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleInvalidParameters(HandlerMethodValidationException e) {
        List<ErrorResponse.Detail> details = e.getAllErrors().stream()
                .map(GlobalExceptionHandler::detail)
                .toList();
        return validationFailed(details);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException e) {
        log.warn("MALFORMED_REQUEST_BODY: {}", e.getMessage());
        return respond(400, "MALFORMED_REQUEST_BODY", "Request body is missing or malformed", null);
    }

    /**
     * Spring Security's authorization and authentication failures (for example from {@code @PreAuthorize}) become 403
     * and 401; Spring MVC's own errors (404, 405, 415...) keep their status; anything else is an unexpected 500.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleOther(Exception e) {
        if (isInstanceOf(e, ACCESS_DENIED)) {
            log.warn("FORBIDDEN -> HTTP 403: {}", e.getMessage());
            return respond(403, ForbiddenException.DEFAULT.code(), ForbiddenException.DEFAULT.defaultMessage(), null);
        }
        if (isInstanceOf(e, AUTHENTICATION)) {
            log.warn("UNAUTHENTICATED -> HTTP 401: {}", e.getMessage());
            return respond(
                    401, UnauthorizedException.DEFAULT.code(), UnauthorizedException.DEFAULT.defaultMessage(), null);
        }
        if (e instanceof org.springframework.web.ErrorResponse spring) {
            int status = spring.getStatusCode().value();
            HttpStatus known = HttpStatus.resolve(status);
            String code = switch (status) {
                case 404 -> "NOT_FOUND";
                case 405 -> "METHOD_NOT_ALLOWED";
                case 415 -> "UNSUPPORTED_MEDIA_TYPE";
                default -> "HTTP_" + status;
            };
            String message = known != null ? known.getReasonPhrase() : "Request failed";
            if (status >= 500) {
                log.error("{} -> HTTP {}", code, status, e);
            } else {
                log.warn("{} -> HTTP {}: {}", code, status, e.getMessage());
            }
            ResponseEntity<ErrorResponse> response = respond(status, code, message, null);
            return ResponseEntity.status(status)
                    .headers(spring.getHeaders())
                    .body(response.getBody());
        }
        log.error("Unhandled exception -> HTTP 500", e);
        return respond(500, "INTERNAL_ERROR", "An unexpected error occurred", null);
    }

    private static boolean isInstanceOf(Throwable e, String className) {
        for (Class<?> c = e.getClass(); c != null; c = c.getSuperclass()) {
            if (c.getName().equals(className)) {
                return true;
            }
        }
        return false;
    }

    private ResponseEntity<ErrorResponse> validationFailed(List<ErrorResponse.Detail> details) {
        log.warn("VALIDATION_FAILED: {} problem(s)", details.size());
        return respond(400, "VALIDATION_FAILED", "Request validation failed", details);
    }

    /**
     * Builds the standard error response and fills in the trace id from the MDC. Subclasses use it for the exceptions
     * they add, so every error leaves through the same door.
     *
     * @param details field-level problems, or {@code null}
     */
    protected ResponseEntity<ErrorResponse> respond(
            int status, String code, String message, List<ErrorResponse.Detail> details) {
        String traceId = traceIdKey == null ? null : MDC.get(traceIdKey);
        return ResponseEntity.status(status).body(ErrorResponse.of(code, message, details, traceId));
    }

    private static ErrorResponse.Detail detail(MessageSourceResolvable error) {
        String field = error instanceof FieldError fe ? fe.getField() : null;
        return new ErrorResponse.Detail(field, error.getDefaultMessage());
    }
}
