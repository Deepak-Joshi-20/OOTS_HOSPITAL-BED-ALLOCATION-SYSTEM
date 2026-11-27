package com.blossomcare.hospital.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Represents the clinical disposition outcome when a patient is discharged
 * from an inpatient bed.
 */
public enum DischargeOutcome {
    RECOVERED_HOME("Recovered · Home"),
    TRANSFERRED_REHAB("Transferred · Rehab"),
    OUTPATIENT_FOLLOW_UP("Outpatient Follow-up");

    private final String displayName;

    DischargeOutcome(String displayName) {
        this.displayName = displayName;
    }

    @JsonValue
    public String getDisplayName() {
        return displayName;
    }

    @JsonCreator
    public static DischargeOutcome fromString(String value) {
        if (value == null || value.isBlank()) {
            return RECOVERED_HOME;
        }
        String normalized = value.trim();
        for (DischargeOutcome outcome : values()) {
            if (outcome.name().equalsIgnoreCase(normalized)
                    || outcome.displayName.equalsIgnoreCase(normalized)) {
                return outcome;
            }
        }
        String upper = normalized.toUpperCase();
        if (upper.contains("REHAB") || upper.contains("TRANSFER")) {
            return TRANSFERRED_REHAB;
        }
        if (upper.contains("OUTPATIENT") || upper.contains("FOLLOW")) {
            return OUTPATIENT_FOLLOW_UP;
        }
        if (upper.contains("RECOVER") || upper.contains("HOME")) {
            return RECOVERED_HOME;
        }
        throw new IllegalArgumentException("Unknown DischargeOutcome: " + value);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
