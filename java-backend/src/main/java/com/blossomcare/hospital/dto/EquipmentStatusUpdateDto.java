package com.blossomcare.hospital.dto;

import com.blossomcare.hospital.model.MedicalEquipment;

/**
 * DTO for updating medical equipment availability or calibration condition.
 */
public class EquipmentStatusUpdateDto {

    private String availability;
    private String condition;

    public MedicalEquipment.AvailabilityStatus resolveAvailability() {
        if (availability == null || availability.isBlank()) {
            return null;
        }
        return MedicalEquipment.AvailabilityStatus.valueOf(availability.trim().toUpperCase().replace(' ', '_'));
    }

    public MedicalEquipment.EquipmentCondition resolveCondition() {
        if (condition == null || condition.isBlank()) {
            return null;
        }
        return MedicalEquipment.EquipmentCondition.valueOf(condition.trim().toUpperCase().replace(' ', '_'));
    }

    public String getAvailability() {
        return availability;
    }

    public void setAvailability(String availability) {
        this.availability = availability;
    }

    public String getCondition() {
        return condition;
    }

    public void setCondition(String condition) {
        this.condition = condition;
    }
}
