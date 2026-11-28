package com.blossomcare.hospital.service;

import com.blossomcare.hospital.model.Bed;
import com.blossomcare.hospital.model.ICUBed;
import com.blossomcare.hospital.model.Patient;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Strict clinical compliance Strategy implementation of {@link BedAllocationPolicy}.
 *
 * <p>Registered as Spring bean {@code "strict"}: refuses cross-ward placement
 * even under staff override when mandatory ICU, ventilator, or negative-pressure isolation
 * hardware is missing, ensuring zero clinical equipment compromises.</p>
 */
@Service("strict")
public class StrictSpecialtyAllocationPolicy implements BedAllocationPolicy {

    @Override
    public AllocationPolicyMode getPolicyMode() {
        return AllocationPolicyMode.STRICT;
    }

    @Override
    public boolean canAllocate(Patient patient, Bed bed, boolean staffOverride) {
        if (patient == null || bed == null || !bed.isAvailable()) {
            return false;
        }
        // Even under override, Strict policy never compromises ventilator, isolation, or ICU requirements.
        if (patient.isNeedsVentilator() && !bed.isHasVentilator()) {
            return false;
        }
        if (patient.isNeedsIsolation() && !bed.isIsolationCapable()) {
            return false;
        }
        if (patient.requiresIntensiveCare() && !(bed instanceof ICUBed)) {
            return false;
        }
        if (!staffOverride && bed.getWardType() != patient.getRequiredWardType()) {
            return false;
        }
        return bed.isSuitableFor(patient) || (staffOverride && bed.getWardType() == patient.getRequiredWardType());
    }

    @Override
    public int evaluateCompatibilityScore(Patient patient, Bed bed) {
        if (patient == null || bed == null) {
            throw new IllegalArgumentException("Patient and Bed must not be null when scoring compatibility.");
        }
        int baseScore = bed.calculateSuitabilityScore(patient);
        if (bed.getWardType() != patient.getRequiredWardType()) {
            // Penalize non-exact specialty wards heavily under Strict Specialty mode
            return Math.max(0, baseScore - 40);
        }
        return Math.min(100, baseScore + 5);
    }

    @Override
    public List<Bed> rankAvailableBedsForPatient(Patient patient, List<Bed> candidateBeds) {
        if (patient == null || candidateBeds == null) {
            return List.of();
        }
        return candidateBeds.stream()
                .filter(Bed::isAvailable)
                .sorted(Comparator
                        .comparing((Bed bed) -> !canAllocate(patient, bed, false))
                        .thenComparing(Comparator.comparingInt((Bed bed) -> evaluateCompatibilityScore(patient, bed)).reversed())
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
