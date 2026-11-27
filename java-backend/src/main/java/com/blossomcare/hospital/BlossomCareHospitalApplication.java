package com.blossomcare.hospital;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot 3 entry point for the Blossom Care — Intelligent Hospital Bed Allocation System.
 *
 * <p>Course: Object Oriented Techniques using Java (CCSE0355) — Team G-66</p>
 *
 * <p>Enables component scanning, auto-configuration, Spring MVC REST controllers,
 * Aspect-Oriented Programming ({@code @Aspect}), Jakarta Bean Validation, and
 * domain event publishing across {@code com.blossomcare.hospital}.</p>
 */
@SpringBootApplication
public class BlossomCareHospitalApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlossomCareHospitalApplication.class, args);
    }
}
