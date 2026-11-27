package com.blossomcare.hospital.dto;

import com.blossomcare.hospital.model.Admission;
import com.blossomcare.hospital.model.AllocationRequest;
import com.blossomcare.hospital.model.Bed;
import com.blossomcare.hospital.model.DischargeRecord;
import com.blossomcare.hospital.model.GeneralBed;
import com.blossomcare.hospital.model.ICUBed;
import com.blossomcare.hospital.model.MedicalEquipment;
import com.blossomcare.hospital.model.Patient;
import com.blossomcare.hospital.model.Staff;
import com.blossomcare.hospital.model.VitalSigns;
import com.blossomcare.hospital.model.Ward;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Spring {@link Component} mapping rich OOP domain entities into structured
 * REST API JSON projections using Java 17 {@code instanceof} pattern matching.
 */
@Component
public class ResponseMapper {

    public Map<String, Object> toPatientMap(Patient p) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", p.getId());
        map.put("name", p.getName());
        map.put("age", p.getAge());
        map.put("gender", p.getGender());
        map.put("bloodGroup", p.getBloodGroup());
        map.put("diagnosis", p.getDiagnosis());
        map.put("acuity", p.getAcuity().getDisplayName());
        map.put("requiredWardType", p.getRequiredWardType().getDisplayName());
        map.put("needsVentilator", p.isNeedsVentilator());
        map.put("needsIsolation", p.isNeedsIsolation());
        map.put("priorityScore", p.getPriorityScore());
        map.put("status", p.getStatus().getDisplayName());
        map.put("assignedBedId", p.getAssignedBedId());
        map.put("attendingPhysician", p.getAttendingDoctor());
        map.put("attendingDoctor", p.getAttendingDoctor());
        map.put("contactPhone", p.getEmergencyContact());
        map.put("notes", p.getNotes());
        map.put("admittedAt", p.getAdmittedAt() != null ? p.getAdmittedAt().toString() : null);

        VitalSigns v = p.getVitals();
        Map<String, Object> vitalsMap = new LinkedHashMap<>();
        vitalsMap.put("heartRate", v.getHeartRateBpm());
        vitalsMap.put("spo2", v.getSpo2Percent());
        vitalsMap.put("bloodPressure", v.getBloodPressureMmHg());
        vitalsMap.put("temp", v.getTemperatureCelsius());
        map.put("vitals", vitalsMap);
        return map;
    }

    public Map<String, Object> toBedMap(Bed b) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", b.getId());
        map.put("bedNumber", b.getBedNumber());
        map.put("wardId", b.getWardId());
        map.put("wardName", b.getWardName());
        map.put("wardType", b.getWardType().getDisplayName());
        map.put("bedCategory", b.getBedCategory());
        map.put("floor", b.getFloor());
        map.put("status", b.getStatus().getDisplayName());
        map.put("patientId", b.getPatientId());
        map.put("hasVentilator", b.isHasVentilator());
        map.put("hasTelemetry", b.isHasTelemetry());
        map.put("isolationCapable", b.isIsolationCapable());
        map.put("dailyRate", b.getDailyRateUsd());
        map.put("lastCleanedAt", b.getLastCleanedAt() != null ? b.getLastCleanedAt().toString() : null);
        map.put("equipment", b.getEquipment());

        if (b instanceof ICUBed icuBed) {
            map.put("invasiveHemodynamicMonitoring", icuBed.isInvasiveHemodynamicMonitoring());
            map.put("oxygenLinePsi", icuBed.getOxygenLinePsi());
            map.put("nursingRatio", icuBed.getNursingRatio());
        } else if (b instanceof GeneralBed generalBed) {
            map.put("wingSection", generalBed.getWingSection());
            map.put("stepDownTelemetryCapable", generalBed.isStepDownTelemetryCapable());
        }
        return map;
    }

    public Map<String, Object> toWardMap(Ward w) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", w.getId());
        map.put("name", w.getName());
        map.put("type", w.getType().getDisplayName());
        map.put("floor", w.getFloor());
        map.put("wing", w.getWing());
        map.put("headNurse", w.getHeadNurse());
        map.put("contactExtension", w.getContactExtension());
        map.put("description", w.getDescription());
        map.put("totalCapacity", w.getTotalCapacity());
        map.put("occupiedBeds", w.getOccupiedCount());
        map.put("availableBeds", w.getAvailableCount());
        map.put("cleaningBeds", w.getCleaningCount());
        map.put("maintenanceBeds", w.getMaintenanceCount());
        map.put("occupancyRate", Math.round(w.getOccupancyPercentage() * 10.0) / 10.0);
        return map;
    }

    public Map<String, Object> toAllocationRequestMap(AllocationRequest req) {
        Patient p = req.getPatient();
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", req.getRequestId());
        map.put("patientId", p.getId());
        map.put("patientName", p.getName());
        map.put("age", p.getAge());
        map.put("gender", p.getGender());
        map.put("acuity", p.getAcuity().getDisplayName());
        map.put("requiredWardType", p.getRequiredWardType().getDisplayName());
        map.put("priorityScore", req.getPriorityScore());
        map.put("needsVentilator", p.isNeedsVentilator());
        map.put("needsIsolation", p.isNeedsIsolation());
        map.put("requestedAt", req.getRequestedAt().toString());
        map.put("requestedByStaff", req.getRequestedByStaff());
        map.put("staffOverride", req.isStaffOverride());
        map.put("overrideReason", req.getOverrideReason());
        map.put("diagnosis", p.getDiagnosis());
        return map;
    }

    public Map<String, Object> toAdmissionMap(Admission adm) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", adm.getAdmissionId());
        map.put("patientId", adm.getPatient().getId());
        map.put("patientName", adm.getPatient().getName());
        map.put("bedId", adm.getBed().getId());
        map.put("bedNumber", adm.getBed().getBedNumber());
        map.put("wardId", adm.getWard().getId());
        map.put("wardName", adm.getWard().getName());
        map.put("wardType", adm.getWard().getType().getDisplayName());
        map.put("attendingDoctor", adm.getAttendingPhysician());
        map.put("admittedByStaff", adm.getAdmittedByStaff());
        map.put("admittedAt", adm.getAdmittedAt().toString());
        map.put("compatibilityScore", adm.getSuitabilityScoreAtAllocation());
        map.put("allocatedViaOverride", adm.isAllocatedViaOverride());
        map.put("allocationRationale", adm.getAllocationRationale());
        map.put("status", adm.getState().getLabel());
        map.put("dischargedAt", adm.getDischargedAt() != null ? adm.getDischargedAt().toString() : null);
        return map;
    }

    public Map<String, Object> toDischargeRecordMap(DischargeRecord d) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", d.getId());
        map.put("patientId", d.getPatientId());
        map.put("patientName", d.getPatientName());
        map.put("releasedBedId", d.getReleasedBedId());
        map.put("releasedBedNumber", d.getReleasedBedNumber());
        map.put("wardName", d.getWardName());
        map.put("dischargedBy", d.getDischargedBy());
        map.put("dischargedAt", d.getDischargedAt().toString());
        map.put("outcome", d.getOutcome().getDisplayName());
        map.put("postDischargeBedStatus", d.getPostDischargeBedStatus().getDisplayName());
        map.put("summaryNotes", d.getSummaryNotes());
        return map;
    }

    public Map<String, Object> toMedicalEquipmentMap(MedicalEquipment eq) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", eq.getId());
        map.put("assetTag", eq.getAssetTag());
        map.put("name", eq.getName());
        map.put("category", eq.getCategory());
        map.put("assignedWardId", eq.getAssignedWardId());
        map.put("assignedWardName", eq.getAssignedWardName());
        map.put("availability", eq.getAvailability().name());
        map.put("condition", eq.getCondition().name());
        map.put("lastServicedDate", eq.getLastServicedDate().toString());
        map.put("nextCalibrationDate", eq.getNextCalibrationDate().toString());
        map.put("serialNumber", eq.getSerialNumber());
        map.put("requiresServiceAlert", eq.requiresServiceAlert());
        return map;
    }

    public Map<String, Object> toStaffMap(Staff staff) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", staff.getId());
        map.put("name", staff.getName());
        map.put("email", staff.getEmail());
        map.put("role", staff.getRole().getDisplayName());
        map.put("department", staff.getDepartment());
        map.put("title", staff.getTitle());
        map.put("assignedShift", staff.getAssignedShift());
        map.put("assignedWardIds", staff.getAssignedWardIds());
        map.put("permissions", staff.getRole().getPermissions().stream().map(Enum::name).toList());
        map.put("active", staff.isActive());
        return map;
    }
}
