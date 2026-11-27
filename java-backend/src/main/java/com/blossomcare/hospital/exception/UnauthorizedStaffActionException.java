package com.blossomcare.hospital.exception;

import com.blossomcare.hospital.model.enums.StaffRole;

/**
 * Thrown when a staff member attempts an operation that exceeds their role's
 * RBAC permission set or attempts to operate on an unassigned hospital ward.
 */
public class UnauthorizedStaffActionException extends RuntimeException {

    private final StaffRole staffRole;
    private final StaffRole.Permission requiredPermission;
    private final String wardId;

    public UnauthorizedStaffActionException(StaffRole staffRole, StaffRole.Permission requiredPermission) {
        super(String.format("Role '%s' lacks required permission '%s' to perform this clinical operation.",
                staffRole != null ? staffRole.getDisplayName() : "UNAUTHENTICATED",
                requiredPermission));
        this.staffRole = staffRole;
        this.requiredPermission = requiredPermission;
        this.wardId = null;
    }

    public UnauthorizedStaffActionException(String staffName, StaffRole staffRole, String wardId, String message) {
        super(message);
        this.staffRole = staffRole;
        this.requiredPermission = null;
        this.wardId = wardId;
    }

    public StaffRole getStaffRole() {
        return staffRole;
    }

    public StaffRole.Permission getRequiredPermission() {
        return requiredPermission;
    }

    public String getWardId() {
        return wardId;
    }
}
