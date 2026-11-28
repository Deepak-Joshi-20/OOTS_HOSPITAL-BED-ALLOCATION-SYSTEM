package com.blossomcare.hospital.service;

import com.blossomcare.hospital.model.Bed;
import com.blossomcare.hospital.model.Patient;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Mass-casualty &amp; capacity saturation Strategy implementation of {@link BedAllocationPolicy}.
 *
 * <p>Registered as Spring bean {@code "surge"}: permits controlled overflow and step-down
 * ward placement to clear emergency waiting backlogs while still protecting ventilator-dependent patients.</p>
 */
@Service("surge")
public class EmergencySurgeAllocationPolicy implements BedAllocationPolicy {

    @Override
    public AllocationPolicyMode getPolicyMode() {
        return AllocationPolicyMode.SURGE;
    }

    @Override
    public boolean canAllocate(Patient patient, Bed bed, boolean staffOverride) {
        if (patient == null || bed == null || !bed.isAvailable()) {
            return false;
        }
        // Even in Emergency Surge, ventilator-dependent patients must receive a ventilated bed unless overridden
        if (!staffOverride && patient.isNeedsVentilator() && !bed.isHasVentilator()) {
            return false;
        }
        return true;
    }

    @Override
    public int evaluateCompatibilityScore(Patient patient, Bed bed) {
        if (patient == null || bed == null) {
            throw new IllegalArgumentException("Patient and Bed must not be null when scoring compatibility.");
        }
        int base = bed.calculateSuitabilityScore(patient);
        int surgeBonus = 0;
        if (bed.getWardType() == patient.getRequiredWardType()) {
            surgeBonus += 10;
        } else if (bed.isHasTelemetry()) {
            // Monitored overflow step-down beds receive surge overflow credit
            surgeBonus += 15;
        }
        if (patient.isNeedsVentilator() && !bed.isHasVentilator()) {
            return Math.max(0, base - 50);
        }
        return Math.min(100, base + surgeBonus);
    }

    @Override
    public List<Bed> rankAvailableBedsForPatient(Patient patient, List<Bed> candidateBeds) {
        if (patient == null || candidateBeds == null) {
            return List.of();
        }
        return candidateBeds.stream()
                .filter(Bed::isAvailable)
                .sorted(Comparator
                        .comparingInt((Bed bed) -> evaluateCompatibilityScore(patient, bed))
                        .reversed()
                        .thenComparing(Bed::getBedNumber))
                .collect(Collectors.toList());
    }

    @Override
    public Optional<Bed> selectOptimalBed(Patient patient, List<Bed> candidateBeds, boolean staffOverride) {
        if (patient == null || candidateBeds == null) {
            return Optional.empty();
        }
        return candidateBeds.stream()
                .filter(Bed::isAvailable)
                .filter(bed -> canAllocate(patient, bed, staffOverride))
                .max(Comparator
                        .comparingInt((Bed bed) -> evaluateCompatibilityScore(patient, bed))
                        .thenComparing(Comparator.comparing(Bed::getBedNumber).reversed()));
    }
}
