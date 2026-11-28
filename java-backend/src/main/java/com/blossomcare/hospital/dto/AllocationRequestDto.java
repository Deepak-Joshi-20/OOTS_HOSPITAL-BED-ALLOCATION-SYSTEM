package com.blossomcare.hospital.dto;

import com.blossomcare.hospital.exception.InvalidAllocationRequestException;
import jakarta.validation.constraints.NotBlank;

/**
 * Jakarta-validated Data Transfer Object (DTO) for requesting bed allocation
 * for a waiting patient, with optional ward-scoped {@code staffId} RBAC validation.
 */
public class AllocationRequestDto {

    @NotBlank(message = "Patient ID is required.")
    private String patientId;

    @NotBlank(message = "Bed ID or Bed Number is required.")
    private String bedId;

    private String staffId;
    private String staffActor = "Admissions Coordinator";
    private boolean staffOverride = false;
    private String overrideReason = "";
    private String policyMode = "clinical";

    public void validate() {
        if (patientId == null || patientId.isBlank()) {
            throw new InvalidAllocationRequestException("Patient ID is required.");
        }
        if (bedId == null || bedId.isBlank()) {
            throw new InvalidAllocationRequestException("Bed ID or Bed Number is required.");
        }
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getBedId() {
        return bedId;
    }

    public void setBedId(String bedId) {
        this.bedId = bedId;
    }

    public String getStaffId() {
        return staffId;
    }

    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }

    public String getStaffActor() {
        return staffActor;
    }

    public void setStaffActor(String staffActor) {
        this.staffActor = staffActor;
    }

    public boolean isStaffOverride() {
        return staffOverride;
    }

    public void setStaffOverride(boolean staffOverride) {
        this.staffOverride = staffOverride;
    }

    public String getOverrideReason() {
        return overrideReason;
    }

    public void setOverrideReason(String overrideReason) {
        this.overrideReason = overrideReason;
    }

    public String getPolicyMode() {
        return policyMode;
    }

    public void setPolicyMode(String policyMode) {
        this.policyMode = policyMode;
    }
}
