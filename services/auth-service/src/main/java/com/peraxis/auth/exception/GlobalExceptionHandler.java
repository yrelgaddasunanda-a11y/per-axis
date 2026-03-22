package com.peraxis.auth.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.*;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ── 400 Bad Request ──────────────────────────────────

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
        MethodArgumentNotValidException ex, HttpServletRequest req
    ) {
        Map<String, String> fields = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(err -> {
            String field   = err instanceof FieldError fe ? fe.getField() : err.getObjectName();
            String message = err.getDefaultMessage();
            fields.put(field, message);
        });
        return respond(HttpStatus.BAD_REQUEST, "Validation failed", fields.toString(), req.getRequestURI());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArg(IllegalArgumentException ex, HttpServletRequest req) {
        return respond(HttpStatus.BAD_REQUEST, ex.getMessage(), "BAD_REQUEST", req.getRequestURI());
    }

    // ── 401 Unauthorized ──────────────────────────────────

    @ExceptionHandler({InvalidCredentialsException.class, BadCredentialsException.class})
    public ResponseEntity<ErrorResponse> handleBadCreds(RuntimeException ex, HttpServletRequest req) {
        return respond(HttpStatus.UNAUTHORIZED, ex.getMessage(), "INVALID_CREDENTIALS", req.getRequestURI());
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ErrorResponse> handleInvalidToken(InvalidTokenException ex, HttpServletRequest req) {
        return respond(HttpStatus.UNAUTHORIZED, ex.getMessage(), "INVALID_TOKEN", req.getRequestURI());
    }

    @ExceptionHandler(EmailNotVerifiedException.class)
    public ResponseEntity<ErrorResponse> handleEmailNotVerified(EmailNotVerifiedException ex, HttpServletRequest req) {
        return respond(HttpStatus.UNAUTHORIZED, ex.getMessage(), "EMAIL_NOT_VERIFIED", req.getRequestURI());
    }

    // ── 403 Forbidden ─────────────────────────────────────

    @ExceptionHandler(UserBannedException.class)
    public ResponseEntity<ErrorResponse> handleBanned(UserBannedException ex, HttpServletRequest req) {
        return respond(HttpStatus.FORBIDDEN, ex.getMessage(), "USER_BANNED", req.getRequestURI());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex, HttpServletRequest req) {
        return respond(HttpStatus.FORBIDDEN, "Access denied", "FORBIDDEN", req.getRequestURI());
    }

    // ── 409 Conflict ──────────────────────────────────────

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleUserExists(UserAlreadyExistsException ex, HttpServletRequest req) {
        return respond(HttpStatus.CONFLICT, ex.getMessage(), "USER_ALREADY_EXISTS", req.getRequestURI());
    }

    // ── 500 Internal Server Error ─────────────────────────

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleAll(Exception ex, HttpServletRequest req) {
        log.error("Unhandled exception at {}: {}", req.getRequestURI(), ex.getMessage(), ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR,
            "An unexpected error occurred", "INTERNAL_ERROR", req.getRequestURI());
    }

    // ── Helper ────────────────────────────────────────────

    private ResponseEntity<ErrorResponse> respond(HttpStatus status, String message, String error, String path) {
        return ResponseEntity.status(status).body(
            ErrorResponse.builder()
                .timestamp(Instant.now())
                .status(status.value())
                .error(error)
                .message(message)
                .path(path)
                .build()
        );
    }

    // ── Error response body ───────────────────────────────

    @lombok.Data @lombok.Builder
    public static class ErrorResponse {
        private Instant timestamp;
        private int     status;
        private String  error;
        private String  message;
        private String  path;
    }
}
