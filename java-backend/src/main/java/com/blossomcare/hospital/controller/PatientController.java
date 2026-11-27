package com.blossomcare.hospital.controller;

import com.blossomcare.hospital.dto.PatientRegistrationDto;
import com.blossomcare.hospital.dto.ResponseMapper;
import com.blossomcare.hospital.model.AllocationRequest;
import com.blossomcare.hospital.model.Patient;
import com.blossomcare.hospital.model.VitalSigns;
import com.blossomcare.hospital.service.AllocationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Spring MVC {@link RestController} managing patient registration and lookup endpoints
 * under {@code /api/v1/patients}.
 */
@RestController
@RequestMapping("/api/v1/patients")
public class PatientController {

    private final AllocationService allocationService;
    private final ResponseMapper mapper;

    public PatientController(AllocationService allocationService, ResponseMapper mapper) {
        this.allocationService = allocationService;
        this.mapper = mapper;
    }

    @GetMapping
    public List<Map<String, Object>> getAllPatients() {
        return allocationService.getAllPatients().stream()
                .map(mapper::toPatientMap)
                .toList();
    }

    @GetMapping("/{patientId}")
    public Map<String, Object> getPatientById(@PathVariable String patientId) {
        return mapper.toPatientMap(allocationService.getPatientById(patientId));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> registerPatient(@Valid @RequestBody PatientRegistrationDto dto) {
        dto.validate();
        String id = (dto.getId() != null && !dto.getId().isBlank())
                ? dto.getId().trim()
                : "PAT-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        VitalSigns vitals = dto.getVitals() != null
                ? new VitalSigns(
                        dto.getVitals().getHeartRate(),
                        dto.getVitals().getSpo2(),
                        dto.getVitals().getBp(),
                        dto.getVitals().getTempC()
                )
                : VitalSigns.defaultStableVitals();

        Patient patient = new Patient(
                id,
                dto.getName(),
                dto.getAge(),
                dto.getGender(),
                dto.getBloodGroup(),
                dto.getDiagnosis(),
                dto.getAcuity(),
                dto.getRequiredWardType(),
                dto.isNeedsVentilator(),
                dto.isNeedsIsolation(),
                dto.getAttendingDoctor(),
                dto.getEmergencyContact(),
                dto.getNotes(),
                vitals
        );

        AllocationRequest request = allocationService.registerPatientForAdmission(patient, "Admissions REST API");
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toAllocationRequestMap(request));
    }
}
