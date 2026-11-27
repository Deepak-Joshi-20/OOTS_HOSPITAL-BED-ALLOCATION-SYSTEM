package com.blossomcare.hospital.controller;

import com.blossomcare.hospital.dto.ResponseMapper;
import com.blossomcare.hospital.service.AllocationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Spring MVC {@link RestController} exposing hospital wards and capacity telemetry.
 */
@RestController
@RequestMapping("/api/v1/wards")
public class WardController {

    private final AllocationService allocationService;
    private final ResponseMapper mapper;

    public WardController(AllocationService allocationService, ResponseMapper mapper) {
        this.allocationService = allocationService;
        this.mapper = mapper;
    }

    @GetMapping
    public List<Map<String, Object>> getAllWards() {
        return allocationService.getAllWards().stream()
                .map(mapper::toWardMap)
                .toList();
    }

    @GetMapping("/{wardId}")
    public Map<String, Object> getWardById(@PathVariable String wardId) {
        return mapper.toWardMap(allocationService.getWardById(wardId));
    }
}
