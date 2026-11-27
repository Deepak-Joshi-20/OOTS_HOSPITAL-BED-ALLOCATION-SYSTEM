package com.blossomcare.hospital.controller;

import com.blossomcare.hospital.dto.ResponseMapper;
import com.blossomcare.hospital.dto.StaffWardAssignmentDto;
import com.blossomcare.hospital.model.Staff;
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
 * Spring MVC {@link RestController} exposing RBAC staff profiles and Administrator
 * ward/shift assignment controls under {@code /api/v1/staff}.
 */
@RestController
@RequestMapping("/api/v1/staff")
public class StaffController {

    private final HospitalRepository repository;
    private final ResponseMapper mapper;

    public StaffController(HospitalRepository repository, ResponseMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @GetMapping
    public List<Map<String, Object>> getAllStaff() {
        return repository.findAllStaff().stream()
                .map(mapper::toStaffMap)
                .toList();
    }

    @RequestMapping(
            value = "/{staffId}/wards",
            method = {RequestMethod.POST, RequestMethod.PATCH, RequestMethod.PUT}
    )
    public Map<String, Object> updateStaffWards(
            @PathVariable String staffId,
            @RequestBody StaffWardAssignmentDto dto
    ) {
        Staff updated = repository.updateStaffWardAssignments(
                staffId,
                dto.getAssignedWardIds(),
                dto.getAssignedShift(),
                dto.getActor()
        );
        return mapper.toStaffMap(updated);
    }
}
