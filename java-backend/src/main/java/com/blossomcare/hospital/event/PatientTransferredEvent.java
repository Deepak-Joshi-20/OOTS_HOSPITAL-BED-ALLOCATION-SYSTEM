package com.blossomcare.hospital.event;

import com.blossomcare.hospital.model.Admission;
import com.blossomcare.hospital.model.Bed;

/**
 * Immutable Java 17 {@code record} Domain Event published whenever an admitted
 * patient undergoes an inter-ward or step-down bed transfer.
 */
public record PatientTransferredEvent(
        Admission previousAdmission,
        Admission newAdmission,
        Bed releasedSourceBed,
        Bed assignedTargetBed,
        String staffActor,
        String reason
) {
}
