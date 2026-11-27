package com.blossomcare.hospital.dto;

import java.time.LocalDateTime;

/**
 * Immutable Java 17 {@code record} reporting Spring Boot runtime &amp; server health status.
 */
public record HealthStatusResponse(
        String status,
        String service,
        String runtime,
        String framework,
        String server,
        String storage,
        LocalDateTime timestamp
) {
}
