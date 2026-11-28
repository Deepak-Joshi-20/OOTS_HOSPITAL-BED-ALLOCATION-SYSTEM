package com.blossomcare.hospital.controller;

import com.blossomcare.hospital.dto.BedStatusUpdateDto;
import com.blossomcare.hospital.dto.ResponseMapper;
import com.blossomcare.hospital.model.Bed;
import com.blossomcare.hospital.service.AllocationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Spring MVC {@link RestController} exposing hospital bed inventory, polymorphic suitability
 * recommendations, environmental sanitization, and bed status updates.
 */
@RestController
@RequestMapping("/api/v1/beds")
public class BedController {

    private final AllocationService allocationService;
    private final ResponseMapper mapper;

    public BedController(AllocationService allocationService, ResponseMapper mapper) {
        this.allocationService = allocationService;
        this.mapper = mapper;
    }

    @GetMapping
    public List<Map<String, Object>> getAllBeds() {
        return allocationService.getAllBeds().stream()
                .map(mapper::toBedMap)
                .toList();
    }

    @GetMapping("/recommendations/{patientId}")
    public List<Map<String, Object>> getRecommendedBeds(
            @PathVariable String patientId,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "clinical") String policy
    ) {
        return allocationService.getRecommendedBedsForPatient(patientId, policy).stream()
                .map(mapper::toBedMap)
                .toList();
    }

    @PostMapping("/{bedId}/sanitize")
    public Map<String, Object> sanitizeBed(@PathVariable String bedId) {
        Bed sanitized = allocationService.markBedAvailableAfterCleaning(bedId, "Environmental Services API");
        return mapper.toBedMap(sanitized);
    }

    @RequestMapping(
            value = "/{bedId}/status",
            method = {RequestMethod.POST, RequestMethod.PATCH, RequestMethod.PUT}
    )
    public Map<String, Object> updateBedStatus(
            @PathVariable String bedId,
            @Valid @RequestBody BedStatusUpdateDto dto
    ) {
        Bed updated = allocationService.updateBedOperationalStatus(bedId, dto.getStatus(), dto.getStaffActor());
        return mapper.toBedMap(updated);
    }
}
