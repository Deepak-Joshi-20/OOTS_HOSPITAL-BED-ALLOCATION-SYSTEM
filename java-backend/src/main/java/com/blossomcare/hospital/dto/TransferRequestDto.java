package com.blossomcare.hospital.dto;

import com.blossomcare.hospital.exception.InvalidAllocationRequestException;
import com.blossomcare.hospital.model.enums.BedStatus;
import jakarta.validation.constraints.NotBlank;

/**
 * Jakarta-validated Data Transfer Object (DTO) for transferring an admitted patient
 * from their current hospital bed to a destination ward bed (step-down or escalation).
 */
public class TransferRequestDto {

    @NotBlank(message = "Patient ID is required for transfer.")
    private String patientId;

    @NotBlank(message = "Target Bed ID or Bed Number is required.")
    private String targetBedId;

    private String staffId;
    private String staffActor = "Admissions Coordinator";
    private String transferReason = "Clinical Step-Down / Acuity Reassignment";
    private boolean staffOverride = false;
    private String policyMode = "clinical";
    private BedStatus sourceBedPostTransferStatus = BedStatus.CLEANING;

    public void validate() {
        if (patientId == null || patientId.isBlank()) {
            throw new InvalidAllocationRequestException("Patient ID is required for bed transfer.");
        }
        if (targetBedId == null || targetBedId.isBlank()) {
            throw new InvalidAllocationRequestException("Target bed ID or bed number is required.");
        }
        if (sourceBedPostTransferStatus == BedStatus.OCCUPIED) {
            throw new InvalidAllocationRequestException("Source bed post-transfer status cannot be OCCUPIED.");
        }
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getTargetBedId() {
        return targetBedId;
    }

    public void setTargetBedId(String targetBedId) {
        this.targetBedId = targetBedId;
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

    public String getTransferReason() {
        return transferReason;
    }

    public void setTransferReason(String transferReason) {
        this.transferReason = transferReason;
    }

    public boolean isStaffOverride() {
        return staffOverride;
    }

    public void setStaffOverride(boolean staffOverride) {
        this.staffOverride = staffOverride;
    }

    public String getPolicyMode() {
        return policyMode;
    }

    public void setPolicyMode(String policyMode) {
        this.policyMode = policyMode;
    }

    public BedStatus getSourceBedPostTransferStatus() {
        return sourceBedPostTransferStatus;
    }

    public void setSourceBedPostTransferStatus(BedStatus sourceBedPostTransferStatus) {
        this.sourceBedPostTransferStatus = sourceBedPostTransferStatus;
    }
}
