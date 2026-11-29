package com.devsphere.backend.exception;

import com.devsphere.backend.dto.ApiDtos.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.devsphere.backend.service.FileStorageService;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(ApiExceptionHandler.class);
    @ExceptionHandler(ApiException.class)
    ResponseEntity<ErrorResponse> handleApiException(ApiException exception, HttpServletRequest request) {
        return response(exception.status(), exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException exception, HttpServletRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            fields.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return response(HttpStatus.BAD_REQUEST, "Request validation failed.", request, fields);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ErrorResponse> handleStatus(ResponseStatusException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        return response(status, exception.getReason() == null ? status.getReasonPhrase() : exception.getReason(), request, Map.of());
    }

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<ErrorResponse> handleBadCredentials(HttpServletRequest request) {
        return response(HttpStatus.UNAUTHORIZED, "Invalid username/email or password.", request, Map.of());
    }

    @ExceptionHandler(AuthenticationServiceException.class)
    ResponseEntity<ErrorResponse> handleAuthenticationService(AuthenticationServiceException exception,
                                                               HttpServletRequest request) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ApiException apiException) {
                return response(apiException.status(), apiException.getMessage(), request, Map.of());
            }
            cause = cause.getCause();
        }
        return response(HttpStatus.SERVICE_UNAVAILABLE, "Authentication service is unavailable.", request, Map.of());
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ErrorResponse> handleDatabase(DataAccessException exception, HttpServletRequest request) {
        String username = System.getenv("DEVSPHERE_DB_USER");
        String password = System.getenv("DEVSPHERE_DB_PASSWORD");
        String message = username == null || username.isBlank() || password == null || password.isBlank()
                ? "Database configuration is missing. Set DEVSPHERE_DB_USER and DEVSPHERE_DB_PASSWORD."
                : "Database service is unavailable. Verify DEVSPHERE_DB_URL and database connectivity.";
        return response(HttpStatus.SERVICE_UNAVAILABLE, message, request, Map.of());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException exception, HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ErrorResponse> handleUploadSize(HttpServletRequest request) {
        return response(HttpStatus.PAYLOAD_TOO_LARGE, "Uploaded file exceeds the configured size limit.", request, Map.of());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorResponse> handleUnreadable(HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "Request body is malformed or contains an unsupported value.", request, Map.of());
    }

    @ExceptionHandler(FileStorageService.StorageException.class)
    ResponseEntity<ErrorResponse> handleStorage(FileStorageService.StorageException exception,
                                                HttpServletRequest request) {
        LOGGER.error("File storage operation failed for {}.", request.getRequestURI(), exception);
        return response(HttpStatus.INTERNAL_SERVER_ERROR, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponse> handleUnexpected(Exception exception, HttpServletRequest request) {
        LOGGER.error("Unhandled API error for {}.", request.getRequestURI(), exception);
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "The request could not be completed.", request, Map.of());
    }

    private ResponseEntity<ErrorResponse> response(
            HttpStatus status,
            String message,
            HttpServletRequest request,
            Map<String, String> fields
    ) {
        ErrorResponse body = new ErrorResponse(Instant.now(), status.value(), status.getReasonPhrase(), message, request.getRequestURI(), fields);
        return ResponseEntity.status(status).body(body);
    }
}
