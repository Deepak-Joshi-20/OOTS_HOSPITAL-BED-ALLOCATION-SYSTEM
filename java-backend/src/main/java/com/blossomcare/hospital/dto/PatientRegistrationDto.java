package com.blossomcare.hospital.dto;

import com.blossomcare.hospital.model.enums.AcuityLevel;
import com.blossomcare.hospital.model.enums.WardType;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Jakarta-validated Data Transfer Object (DTO) for registering a new patient and
 * admission request via the Spring Boot REST API.
 */
public class PatientRegistrationDto {

    private String id;

    @NotBlank(message = "Patient name is required.")
    private String name;

    @Min(value = 0, message = "Patient age must be at least 0.")
    @Max(value = 130, message = "Patient age must be at most 130.")
    private int age = -1;

    @NotBlank(message = "Gender is required.")
    private String gender;

    private String bloodGroup = "O+";

    @NotBlank(message = "Primary clinical diagnosis is required.")
    private String diagnosis;

    @NotNull(message = "Clinical acuity level is required.")
    private AcuityLevel acuity;

    @NotNull(message = "Required ward specialty is required.")
    private WardType requiredWardType;

    private boolean needsVentilator;
    private boolean needsIsolation;

    @JsonAlias("attendingPhysician")
    private String attendingDoctor = "Dr. Siddharth Menon";

    @JsonAlias("contactPhone")
    private String emergencyContact = "+1 (555) 019-2831";

    private String notes = "";

    @Valid
    private VitalsDto vitals;

    public static class VitalsDto {
        @Min(value = 20, message = "Heart rate must be between 20 and 300 BPM.")
        @Max(value = 300, message = "Heart rate must be between 20 and 300 BPM.")
        private int heartRate = 76;

        @Min(value = 40, message = "SpO2 must be between 40% and 100%.")
        @Max(value = 100, message = "SpO2 must be between 40% and 100%.")
        private int spo2 = 98;

        private String bp = "120/78";

        private double tempC = 36.8;

        public int getHeartRate() {
            return heartRate;
        }

        public void setHeartRate(int heartRate) {
            this.heartRate = heartRate;
        }

        public int getSpo2() {
            return spo2;
        }

        public void setSpo2(int spo2) {
            this.spo2 = spo2;
        }

        public String getBp() {
            return bp;
        }

        public void setBp(String bp) {
            this.bp = bp;
        }

        public double getTempC() {
            return tempC;
        }

        public void setTempC(double tempC) {
            this.tempC = tempC;
        }
    }

    public void validate() {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Patient name is required.");
        }
        if (age < 0 || age > 130) {
            throw new IllegalArgumentException("Patient age must be between 0 and 130.");
        }
        if (gender == null || gender.isBlank()) {
            throw new IllegalArgumentException("Gender is required.");
        }
        if (diagnosis == null || diagnosis.isBlank()) {
            throw new IllegalArgumentException("Primary clinical diagnosis is required.");
        }
        if (acuity == null) {
            throw new IllegalArgumentException("Clinical acuity level is required.");
        }
        if (requiredWardType == null) {
            throw new IllegalArgumentException("Required ward specialty is required.");
        }
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getBloodGroup() {
        return bloodGroup;
    }

    public void setBloodGroup(String bloodGroup) {
        this.bloodGroup = bloodGroup;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public AcuityLevel getAcuity() {
        return acuity;
    }

    public void setAcuity(AcuityLevel acuity) {
        this.acuity = acuity;
    }

    public WardType getRequiredWardType() {
        return requiredWardType;
    }

    public void setRequiredWardType(WardType requiredWardType) {
        this.requiredWardType = requiredWardType;
    }

    public boolean isNeedsVentilator() {
        return needsVentilator;
    }

    public void setNeedsVentilator(boolean needsVentilator) {
        this.needsVentilator = needsVentilator;
    }

    public boolean isNeedsIsolation() {
        return needsIsolation;
    }

    public void setNeedsIsolation(boolean needsIsolation) {
        this.needsIsolation = needsIsolation;
    }

    public String getAttendingDoctor() {
        return attendingDoctor;
    }

    public void setAttendingDoctor(String attendingDoctor) {
        this.attendingDoctor = attendingDoctor;
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public void setEmergencyContact(String emergencyContact) {
        this.emergencyContact = emergencyContact;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public VitalsDto getVitals() {
        return vitals;
    }

    public void setVitals(VitalsDto vitals) {
        this.vitals = vitals;
    }
}
