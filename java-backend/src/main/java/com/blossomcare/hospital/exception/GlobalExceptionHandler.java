package com.blossomcare.hospital.exception;

import com.blossomcare.hospital.dto.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Global Spring Boot {@link RestControllerAdvice} translating domain, validation,
 * authorization, and resource-lookup exceptions into structured {@link ApiErrorResponse}
 * JSON payloads with appropriate HTTP status codes.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BedUnavailableException.class)
    public ResponseEntity<ApiErrorResponse> handleBedUnavailable(
            BedUnavailableException ex, HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.CONFLICT, "Bed Unavailable", ex.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler(InvalidAllocationRequestException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidAllocation(
            InvalidAllocationRequestException ex, HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.BAD_REQUEST, "Invalid Allocation Request", ex.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler({
            EntityNotFoundException.class,
            PatientNotFoundException.class,
            WardNotFoundException.class
    })
    public ResponseEntity<ApiErrorResponse> handleNotFound(
            RuntimeException ex, HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, "Resource Not Found", ex.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler(UnauthorizedStaffActionException.class)
    public ResponseEntity<ApiErrorResponse> handleUnauthorized(
            UnauthorizedStaffActionException ex, HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.FORBIDDEN, "Forbidden Staff Action", ex.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationErrors(
            MethodArgumentNotValidException ex, HttpServletRequest request
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(error.getField(), error.getDefaultMessage());
        }
        String summary = fieldErrors.values().stream().findFirst()
                .orElse("Request payload failed Bean Validation.");
        ApiErrorResponse payload = new ApiErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Validation Failed",
                summary,
                request.getRequestURI(),
                LocalDateTime.now(),
                fieldErrors
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(payload);
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<ApiErrorResponse> handleBadRequest(
            Exception ex, HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.BAD_REQUEST, "Bad Request", ex.getMessage(), request.getRequestURI());
    }

    private static ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatus status, String error, String message, String path
    ) {
        ApiErrorResponse payload = new ApiErrorResponse(status.value(), error, message, path);
        return ResponseEntity.status(status).body(payload);
    }
}
