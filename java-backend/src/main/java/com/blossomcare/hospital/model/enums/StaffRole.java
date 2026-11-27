package com.blossomcare.hospital.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.EnumSet;
import java.util.Set;

/**
 * Represents Role-Based Access Control (RBAC) roles and granular clinical permissions
 * for hospital personnel in the Blossom Care platform.
 */
public enum StaffRole {
    ADMINISTRATOR(
            "Administrator",
            EnumSet.allOf(Permission.class)
    ),
    ADMISSION_STAFF(
            "Admission Staff",
            EnumSet.of(
                    Permission.MANAGE_PATIENTS,
                    Permission.CREATE_ADMISSIONS,
                    Permission.ALLOCATE_BEDS,
                    Permission.OVERRIDE_ALLOCATION_POLICY,
                    Permission.UPDATE_BED_STATUS,
                    Permission.VIEW_ANALYTICS,
                    Permission.MANAGE_APPOINTMENTS,
                    Permission.MANAGE_DOCTORS
            )
    ),
    WARD_STAFF(
            "Ward Staff",
            EnumSet.of(
                    Permission.MANAGE_DISCHARGES,
                    Permission.UPDATE_BED_STATUS,
                    Permission.MANAGE_EQUIPMENT
            )
    );

    public enum Permission {
        MANAGE_STAFF,
        MANAGE_WARDS,
        MANAGE_SETTINGS,
        VIEW_AUDIT_LOGS,
        MANAGE_PATIENTS,
        CREATE_ADMISSIONS,
        ALLOCATE_BEDS,
        OVERRIDE_ALLOCATION_POLICY,
        MANAGE_DISCHARGES,
        UPDATE_BED_STATUS,
        VIEW_ANALYTICS,
        MANAGE_APPOINTMENTS,
        MANAGE_DOCTORS,
        MANAGE_BILLING,
        MANAGE_EQUIPMENT
    }

    private final String displayName;
    private final Set<Permission> permissions;

    StaffRole(String displayName, Set<Permission> permissions) {
        this.displayName = displayName;
        this.permissions = EnumSet.copyOf(permissions);
    }

    @JsonValue
    public String getDisplayName() {
        return displayName;
    }

    public Set<Permission> getPermissions() {
        return EnumSet.copyOf(permissions);
    }

    public boolean hasPermission(Permission permission) {
        return permission != null && permissions.contains(permission);
    }

    @JsonCreator
    public static StaffRole fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Staff role cannot be null or blank.");
        }
        String normalized = value.trim();
        for (StaffRole role : values()) {
            if (role.name().equalsIgnoreCase(normalized)
                    || role.displayName.equalsIgnoreCase(normalized)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown StaffRole: " + value);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
