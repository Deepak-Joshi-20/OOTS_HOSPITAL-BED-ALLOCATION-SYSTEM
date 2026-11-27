package com.blossomcare.hospital.dto;

import com.blossomcare.hospital.model.enums.BedStatus;
import com.blossomcare.hospital.model.enums.DischargeOutcome;
import jakarta.validation.constraints.NotBlank;

/**
 * Jakarta-validated Data Transfer Object (DTO) for discharging an admitted patient
 * and releasing their assigned hospital bed.
 */
public class DischargeRequestDto {

    @NotBlank(message = "Patient ID is required for discharge.")
    private String patientId;

    private DischargeOutcome outcome = DischargeOutcome.RECOVERED_HOME;
    private BedStatus postDischargeBedStatus = BedStatus.CLEANING;
    private String dischargedBy = "Attending Physician";
    private String summaryNotes = "Patient stabilized and cleared for discharge.";

    public void validate() {
        if (patientId == null || patientId.isBlank()) {
            throw new IllegalArgumentException("Patient ID is required for discharge.");
        }
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public DischargeOutcome getOutcome() {
        return outcome;
    }

    public void setOutcome(DischargeOutcome outcome) {
        this.outcome = outcome;
    }

    public BedStatus getPostDischargeBedStatus() {
        return postDischargeBedStatus;
    }

    public void setPostDischargeBedStatus(BedStatus postDischargeBedStatus) {
        this.postDischargeBedStatus = postDischargeBedStatus;
    }

    public String getDischargedBy() {
        return dischargedBy;
    }

    public void setDischargedBy(String dischargedBy) {
        this.dischargedBy = dischargedBy;
    }

    public String getSummaryNotes() {
        return summaryNotes;
    }

    public void setSummaryNotes(String summaryNotes) {
        this.summaryNotes = summaryNotes;
    }
}
