package com.blossomcare.hospital.dto;

import com.blossomcare.hospital.model.enums.BedStatus;
import jakarta.validation.constraints.NotNull;

/**
 * DTO for updating the operational status of a hospital bed ({@code AVAILABLE},
 * {@code CLEANING}, or {@code MAINTENANCE}).
 */
public class BedStatusUpdateDto {

    @NotNull(message = "Target bed status is required.")
    private BedStatus status;

    private String staffActor = "Bed Operations";

    public BedStatus getStatus() {
        return status;
    }

    public void setStatus(BedStatus status) {
        this.status = status;
    }

    public String getStaffActor() {
        return staffActor;
    }

    public void setStaffActor(String staffActor) {
        this.staffActor = staffActor;
    }
}
