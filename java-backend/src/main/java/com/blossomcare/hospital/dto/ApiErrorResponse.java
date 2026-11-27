package com.blossomcare.hospital.dto;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Immutable Java 17 {@code record} representing a standardized REST API error payload
 * emitted by {@link com.blossomcare.hospital.exception.GlobalExceptionHandler}.
 */
public record ApiErrorResponse(
        int status,
        String error,
        String message,
        String path,
        LocalDateTime timestamp,
        Map<String, String> fieldErrors
) {
    public ApiErrorResponse(int status, String error, String message, String path) {
        this(status, error, message, path, LocalDateTime.now(), Map.of());
    }
}
