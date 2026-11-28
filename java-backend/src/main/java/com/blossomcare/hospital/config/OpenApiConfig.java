package com.blossomcare.hospital.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 3 &amp; Swagger UI configuration for the Blossom Care Intelligent Hospital
 * Bed Allocation System REST API.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Blossom Care — Intelligent Hospital Bed Allocation API",
                version = "1.0.0",
                description = "Spring Boot 3 & Advanced Object-Oriented Java 17 REST API for clinical bed allocation, "
                        + "multi-strategy priority triage, inter-ward patient transfers, ward-scoped RBAC, "
                        + "patient discharges, medical equipment telemetry, and clinical audit tracing "
                        + "(Course CCSE0355 · Team G-66).",
                contact = @Contact(
                        name = "Blossom Care Engineering Team (G-66)",
                        url = "https://github.com/Deepak-Joshi-20/OOTS_HOSPITAL-BED-ALLOCATION-SYSTEM"
                ),
                license = @License(
                        name = "Academic Open Source (CCSE0355)"
                )
        ),
        servers = {
                @Server(url = "http://localhost:8080", description = "Local Spring Boot 3 Embedded Tomcat Server")
        }
)
public class OpenApiConfig {
}
