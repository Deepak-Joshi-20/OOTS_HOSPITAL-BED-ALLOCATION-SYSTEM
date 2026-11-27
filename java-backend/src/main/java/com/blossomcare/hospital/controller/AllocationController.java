package com.blossomcare.hospital.controller;

import com.blossomcare.hospital.dto.AllocationRequestDto;
import com.blossomcare.hospital.dto.ResponseMapper;
import com.blossomcare.hospital.model.Admission;
import com.blossomcare.hospital.model.Staff;
import com.blossomcare.hospital.repository.HospitalRepository;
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
import java.util.Optional;

/**
 * Spring MVC {@link RestController} handling priority waiting-list queries,
 * active admissions, automated priority allocation, and ward-scoped staff bed assignment.
 */
@RestController
@RequestMapping("/api/v1")
public class AllocationController {

    private final AllocationService allocationService;
    private final HospitalRepository repository;
    private final ResponseMapper mapper;

    public AllocationController(
            AllocationService allocationService,
            HospitalRepository repository,
            ResponseMapper mapper
    ) {
        this.allocationService = allocationService;
        this.repository = repository;
        this.mapper = mapper;
    }

    @GetMapping("/waiting-list")
    public List<Map<String, Object>> getPriorityWaitingList() {
        return allocationService.getPriorityOrderedWaitingQueue().stream()
                .map(mapper::toAllocationRequestMap)
                .toList();
    }

    @GetMapping("/admissions")
    public List<Map<String, Object>> getAdmissions() {
        return allocationService.getAdmissions().stream()
                .map(mapper::toAdmissionMap)
                .toList();
    }

    @PostMapping("/allocations")
    public ResponseEntity<Map<String, Object>> allocateBed(@Valid @RequestBody AllocationRequestDto dto) {
        dto.validate();
        Admission admission;
        if (dto.getStaffId() != null && !dto.getStaffId().isBlank()) {
            Staff staffMember = repository.findStaffById(dto.getStaffId());
            admission = allocationService.allocateBed(
                    dto.getPatientId(),
                    dto.getBedId(),
                    staffMember,
                    dto.isStaffOverride(),
                    dto.getOverrideReason()
            );
        } else {
            admission = allocationService.allocateBed(
                    dto.getPatientId(),
                    dto.getBedId(),
                    dto.getStaffActor(),
                    dto.isStaffOverride(),
                    dto.getOverrideReason()
            );
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toAdmissionMap(admission));
    }

    @PostMapping("/allocations/next-priority")
    public ResponseEntity<Map<String, Object>> allocateNextHighestPriority() {
        Optional<Admission> admissionOpt =
                allocationService.allocateNextHighestPriorityPatient("Priority Allocation Engine");
        return admissionOpt
                .map(adm -> ResponseEntity.status(HttpStatus.CREATED).body(mapper.toAdmissionMap(adm)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
