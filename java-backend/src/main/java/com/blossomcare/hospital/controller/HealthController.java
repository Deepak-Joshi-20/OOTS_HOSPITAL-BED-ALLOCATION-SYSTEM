package com.blossomcare.hospital.controller;

import com.blossomcare.hospital.dto.HealthStatusResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * Spring Boot REST Controller exposing health &amp; runtime telemetry at {@code /api/v1/health}.
 */
@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    @GetMapping
    public HealthStatusResponse health() {
        return new HealthStatusResponse(
                "UP",
                "Blossom Care Hospital Bed Allocation System",
                "Java " + Runtime.version(),
                "Spring Boot 3 (Spring MVC + AOP + Jakarta Validation)",
                "Embedded Apache Tomcat",
                "In-Memory Thread-Safe Generic Repositories",
                LocalDateTime.now()
        );
    }
}
