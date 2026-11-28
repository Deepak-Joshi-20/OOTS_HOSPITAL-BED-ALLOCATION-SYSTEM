package com.blossomcare.hospital.service;

import java.util.Arrays;

/**
 * Supported bed allocation strategy modes selectable dynamically at runtime.
 */
public enum AllocationPolicyMode {

    CLINICAL("clinical", "Clinical Balanced Policy",
            "Standard +50/+25/+20 suitability scoring with ICU protection and optional clinical staff override."),
    STRICT("strict", "Strict Specialty Policy",
            "Enforces exact ward specialty and life-support hardware requirements; permits override only when mandatory hardware is present."),
    SURGE("surge", "Emergency Surge Overflow Policy",
            "Prioritizes immediate admission capacity across step-down and overflow wards during trauma surges while protecting ventilator patients.");

    private final String beanKey;
    private final String displayName;
    private final String description;

    AllocationPolicyMode(String beanKey, String displayName, String description) {
        this.beanKey = beanKey;
        this.displayName = displayName;
        this.description = description;
    }

    public String getBeanKey() {
        return beanKey;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public static AllocationPolicyMode fromString(String value) {
        if (value == null || value.isBlank()) {
            return CLINICAL;
        }
        String normalized = value.trim().toLowerCase();
        if (normalized.contains("strict")) {
            return STRICT;
        }
        if (normalized.contains("surge") || normalized.contains("emergency")) {
            return SURGE;
        }
        return Arrays.stream(values())
                .filter(m -> m.beanKey.equalsIgnoreCase(normalized) || m.name().equalsIgnoreCase(normalized))
                .findFirst()
                .orElse(CLINICAL);
    }
}
