package com.blossomcare.hospital.event;

import com.blossomcare.hospital.model.Admission;

import java.time.LocalDateTime;

/**
 * Immutable Java 17 {@code record} domain event published via Spring's
 * {@link org.springframework.context.ApplicationEventPublisher} when a patient
 * is allocated an inpatient bed (Observer Pattern).
 */
public record BedAllocatedEvent(
        Admission admission,
        String staffActor,
        boolean staffOverride,
        LocalDateTime occurredAt
) {
    public BedAllocatedEvent(Admission admission, String staffActor, boolean staffOverride) {
        this(admission, staffActor, staffOverride, LocalDateTime.now());
    }
}
