package com.blossomcare.hospital.event;

import com.blossomcare.hospital.model.DischargeRecord;

import java.time.LocalDateTime;

/**
 * Immutable Java 17 {@code record} domain event published when an inpatient is
 * discharged and their hospital bed is released (Observer Pattern).
 */
public record PatientDischargedEvent(
        DischargeRecord dischargeRecord,
        LocalDateTime occurredAt
) {
    public PatientDischargedEvent(DischargeRecord dischargeRecord) {
        this(dischargeRecord, LocalDateTime.now());
    }
}
