package com.example.helpdesk.handler;

import com.example.helpdesk.filter.CorrelationFilter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class AuthExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(AuthExceptionHandler.class);

    private ResponseEntity<ApiError> error(
            int status, String code, String message
    ) {
        return ResponseEntity.status(status)
                .body(new ApiError(
                        code,
                        message,
                        CorrelationFilter.correlation()
                ));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> authenticationError(
            AuthenticationException ex
    ) {
        return error(401, "UNAUTHENTICATED",
                "Invalid username or password");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> accessDenied(
            AccessDeniedException ex
    ) {
        return error(403, "FORBIDDEN",
                "Not allowed for your role");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validationError(
            MethodArgumentNotValidException ex
    ) {
        var field = ex.getBindingResult().getFieldError();

        String message = field == null
                ? "Validation failed"
                : field.getField() + " " + field.getDefaultMessage();

        return error(400, "VALIDATION", message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> invalidJson(
            HttpMessageNotReadableException ex
    ) {
        return error(400, "INVALID_JSON",
                "Request body must be valid JSON");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> statusError(
            ResponseStatusException ex
    ) {
        int status = ex.getStatusCode().value();

        String message = switch (status) {
            case 400 -> "Invalid request";
            case 401 -> "Please log in again";
            case 403 -> "Access denied";
            case 409 -> "Account already exists";
            default -> "Request failed";
        };

        return error(status, "AUTH_ERROR", message);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpectedError(
            Exception ex
    ) {
        log.error("Unexpected authentication error: {}",
                ex.getClass().getSimpleName());

        return error(500, "INTERNAL",
                "Unexpected error");
    }
}
