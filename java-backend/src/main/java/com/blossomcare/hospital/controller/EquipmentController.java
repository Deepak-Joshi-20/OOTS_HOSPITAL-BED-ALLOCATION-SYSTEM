package com.blossomcare.hospital.controller;

import com.blossomcare.hospital.dto.EquipmentStatusUpdateDto;
import com.blossomcare.hospital.dto.ResponseMapper;
import com.blossomcare.hospital.model.MedicalEquipment;
import com.blossomcare.hospital.repository.HospitalRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Spring MVC {@link RestController} managing hospital medical equipment and calibration telemetry.
 */
@RestController
@RequestMapping("/api/v1/equipment")
public class EquipmentController {

    private final HospitalRepository repository;
    private final ResponseMapper mapper;

    public EquipmentController(HospitalRepository repository, ResponseMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @GetMapping
    public List<Map<String, Object>> getAllEquipment() {
        return repository.findAllEquipment().stream()
                .map(mapper::toMedicalEquipmentMap)
                .toList();
    }

    @RequestMapping(
            value = "/{equipmentId}/status",
            method = {RequestMethod.POST, RequestMethod.PATCH, RequestMethod.PUT}
    )
    public Map<String, Object> updateEquipmentStatus(
            @PathVariable String equipmentId,
            @RequestBody EquipmentStatusUpdateDto dto
    ) {
        MedicalEquipment.AvailabilityStatus availability = dto.resolveAvailability();
        MedicalEquipment.EquipmentCondition condition = dto.resolveCondition();
        if (availability == null && condition == null) {
            throw new IllegalArgumentException("Provide at least 'availability' or 'condition' to update equipment status.");
        }
        MedicalEquipment updated = repository.updateEquipmentStatus(equipmentId, availability, condition);
        return mapper.toMedicalEquipmentMap(updated);
    }
}
