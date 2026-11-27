package com.blossomcare.hospital.controller;

import com.blossomcare.hospital.model.AuditLogEntry;
import com.blossomcare.hospital.service.AllocationService;
import com.blossomcare.hospital.service.OccupancyReport;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Spring MVC {@link RestController} exposing real-time hospital occupancy reports
 * and clinical audit trail entries.
 */
@RestController
@RequestMapping("/api/v1")
public class ReportAndAuditController {

    private final AllocationService allocationService;

    public ReportAndAuditController(AllocationService allocationService) {
        this.allocationService = allocationService;
    }

    @GetMapping("/occupancy-report")
    public OccupancyReport getOccupancyReport() {
        return allocationService.generateOccupancyReport();
    }

    @GetMapping("/audit-logs")
    public List<AuditLogEntry> getAuditLogs() {
        return allocationService.getAuditLogs();
    }
}
