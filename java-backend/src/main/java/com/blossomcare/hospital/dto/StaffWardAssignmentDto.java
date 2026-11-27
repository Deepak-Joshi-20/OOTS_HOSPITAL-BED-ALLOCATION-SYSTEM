package com.blossomcare.hospital.dto;

import java.util.Set;

/**
 * DTO for Administrators updating a staff member's assigned hospital wards and duty shift.
 */
public class StaffWardAssignmentDto {

    private Set<String> assignedWardIds;
    private String assignedShift;
    private String actor = "Administrator";

    public Set<String> getAssignedWardIds() {
        return assignedWardIds;
    }

    public void setAssignedWardIds(Set<String> assignedWardIds) {
        this.assignedWardIds = assignedWardIds;
    }

    public String getAssignedShift() {
        return assignedShift;
    }

    public void setAssignedShift(String assignedShift) {
        this.assignedShift = assignedShift;
    }

    public String getActor() {
        return actor;
    }

    public void setActor(String actor) {
        this.actor = actor;
    }
}
