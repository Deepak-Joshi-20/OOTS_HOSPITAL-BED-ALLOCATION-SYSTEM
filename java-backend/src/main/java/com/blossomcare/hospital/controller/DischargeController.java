package com.blossomcare.hospital.controller;

import com.blossomcare.hospital.dto.DischargeRequestDto;
import com.blossomcare.hospital.dto.ResponseMapper;
import com.blossomcare.hospital.model.DischargeRecord;
import com.blossomcare.hospital.service.AllocationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Spring MVC {@link RestController} managing patient discharge workflows and bed release.
 */
@RestController
@RequestMapping("/api/v1/discharges")
public class DischargeController {

    private final AllocationService allocationService;
    private final ResponseMapper mapper;

    public DischargeController(AllocationService allocationService, ResponseMapper mapper) {
        this.allocationService = allocationService;
        this.mapper = mapper;
    }

    @GetMapping
    public List<Map<String, Object>> getAllDischarges() {
        return allocationService.getDischargeRecords().stream()
                .map(mapper::toDischargeRecordMap)
                .toList();
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> dischargePatient(@Valid @RequestBody DischargeRequestDto dto) {
        dto.validate();
        DischargeRecord record = allocationService.dischargePatient(
                dto.getPatientId(),
                dto.getOutcome(),
                dto.getPostDischargeBedStatus(),
                dto.getDischargedBy(),
                dto.getSummaryNotes()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toDischargeRecordMap(record));
    }
}
