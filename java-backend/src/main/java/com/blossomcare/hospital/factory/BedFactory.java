package com.blossomcare.hospital.factory;

import com.blossomcare.hospital.model.Bed;
import com.blossomcare.hospital.model.GeneralBed;
import com.blossomcare.hospital.model.ICUBed;
import com.blossomcare.hospital.model.Ward;
import com.blossomcare.hospital.model.enums.BedStatus;
import com.blossomcare.hospital.model.enums.WardType;
import org.springframework.stereotype.Component;

/**
 * Factory Method implementation encapsulating polymorphic instantiation of
 * specialized {@link Bed} subtypes ({@link ICUBed} vs {@link GeneralBed})
 * based on the target {@link Ward}'s clinical specialty.
 */
@Component
public class BedFactory {

    /**
     * Creates a concrete {@link Bed} subclass matching the specified {@link Ward}.
     *
     * @param id               unique bed ID
     * @param bedNumber        human-readable bed code (e.g., {@code ICU-101}, {@code CARD-201})
     * @param ward             target hospital ward
     * @param status           initial operational bed status
     * @param hasVentilator    whether mechanical ventilation is mounted (always applied for ICU)
     * @param hasTelemetry     whether continuous telemetry monitoring is installed
     * @param isolationCapable whether negative-pressure isolation is supported
     * @return concrete {@link ICUBed} or {@link GeneralBed} instance
     */
    public Bed createBedForWard(
            String id,
            String bedNumber,
            Ward ward,
            BedStatus status,
            boolean hasVentilator,
            boolean hasTelemetry,
            boolean isolationCapable
    ) {
        if (ward == null) {
            throw new IllegalArgumentException("Ward cannot be null when creating a bed via BedFactory.");
        }
        if (ward.getType() == WardType.ICU) {
            return new ICUBed(
                    id,
                    bedNumber,
                    ward.getId(),
                    ward.getName(),
                    ward.getFloor(),
                    status,
                    hasVentilator,
                    isolationCapable
            );
        }
        return new GeneralBed(
                id,
                bedNumber,
                ward.getId(),
                ward.getName(),
                ward.getType(),
                ward.getFloor(),
                status,
                hasTelemetry,
                isolationCapable
        );
    }
}
