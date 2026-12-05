package com.example.helpdesk.handler;

import com.example.helpdesk.domain.DuplicateTicket;
import com.example.helpdesk.domain.TicketNotFound;
import com.example.helpdesk.domain.DownstreamUnavailable;
import com.example.helpdesk.domain.DownstreamRejected;
import com.example.helpdesk.filter.CorrelationFilter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;

import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private ResponseEntity<ApiError> error(
            HttpStatus status,
            String code,
            String message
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
        return error(
                HttpStatus.UNAUTHORIZED,
                "UNAUTHENTICATED",
                "bad username or password"
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> accessDenied(
            AccessDeniedException ex
    ) {
        return error(
                HttpStatus.FORBIDDEN,
                "FORBIDDEN",
                "not allowed for your role"
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validationError(
            MethodArgumentNotValidException ex
    ) {
        var field = ex.getBindingResult().getFieldError();

        String message = field == null
                ? "validation failed"
                : field.getField() + " " + field.getDefaultMessage();

        return error(
                HttpStatus.BAD_REQUEST,
                "VALIDATION",
                message
        );
    }

    @ExceptionHandler(TicketNotFound.class)
    public ResponseEntity<ApiError> ticketNotFound(
            TicketNotFound ex
    ) {
        return error(
                HttpStatus.NOT_FOUND,
                "NOT_FOUND",
                ex.getMessage()
        );
    }

    @ExceptionHandler(DuplicateTicket.class)
    public ResponseEntity<ApiError> duplicateTicket(
            DuplicateTicket ex
    ) {
        return error(
                HttpStatus.CONFLICT,
                "DUPLICATE",
                "Ticket with this business key already exists"
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> invalidUuid(
            MethodArgumentTypeMismatchException ex
    ) {
        return error(
                HttpStatus.BAD_REQUEST,
                "VALIDATION",
                "id must be a UUID"
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> invalidJson(
            HttpMessageNotReadableException ex
    ) {
        return error(
                HttpStatus.BAD_REQUEST,
                "VALIDATION",
                "body must be JSON"
        );
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> unsupportedMediaType(
            HttpMediaTypeNotSupportedException ex
    ) {
        return error(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "UNSUPPORTED",
                "Unsupported content type"
        );
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> resourceNotFound(
            NoResourceFoundException ex
    ) {
        return error(
                HttpStatus.NOT_FOUND,
                "NOT_FOUND",
                "Resource not found"
        );
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiError> invalidTransition(
            IllegalStateException ex
    ) {
        return error(
                HttpStatus.CONFLICT,
                "INVALID_TRANSITION",
                "Ticket status transition is not allowed"
        );
    }

    @ExceptionHandler(DownstreamUnavailable.class)
    public ResponseEntity<ApiError> downstreamUnavailable(
            DownstreamUnavailable ex
    ) {
        return error(
                HttpStatus.SERVICE_UNAVAILABLE,
                "DOWNSTREAM",
                "downstream unavailable"
        );
    }

    @ExceptionHandler(DownstreamRejected.class)
    public ResponseEntity<ApiError> downstreamRejected(
            DownstreamRejected ex
    ) {
        return error(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "DOWNSTREAM_REJECTED",
                "downstream rejected the request"
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpectedError(
            Exception ex
    ) {
        log.error(
                "Unexpected error. Type: {}",
                ex.getClass().getSimpleName()
        );

        return error(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL",
                "unexpected error"
        );
    }
}