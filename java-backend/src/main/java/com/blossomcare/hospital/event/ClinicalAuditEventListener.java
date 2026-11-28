package com.blossomcare.hospital.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Spring Observer component listening to clinical bed allocation and discharge events
 * published asynchronously/synchronously by {@link com.blossomcare.hospital.service.AllocationService}.
 */
@Component
public class ClinicalAuditEventListener {

    private static final Logger log = LoggerFactory.getLogger(ClinicalAuditEventListener.class);

    @EventListener
    public void onBedAllocated(BedAllocatedEvent event) {
        log.info("[DOMAIN EVENT] BedAllocatedEvent | Admission={} | Patient={} | Bed={} | Override={} | By={}",
                event.admission().getAdmissionId(),
                event.admission().getPatient().getId(),
                event.admission().getBed().getBedNumber(),
                event.staffOverride(),
                event.staffActor());
    }

    @EventListener
    public void onPatientDischarged(PatientDischargedEvent event) {
        log.info("[DOMAIN EVENT] PatientDischargedEvent | Discharge={} | Patient={} | ReleasedBed={} | NextStatus={}",
                event.dischargeRecord().getId(),
                event.dischargeRecord().getPatientId(),
                event.dischargeRecord().getReleasedBedNumber(),
                event.dischargeRecord().getPostDischargeBedStatus());
    }

    @EventListener
    public void onPatientTransferred(PatientTransferredEvent event) {
        log.info("[DOMAIN EVENT] PatientTransferredEvent | Patient={} | FromBed={} -> ToBed={} | PrevAdm={} | NewAdm={} | By={}",
                event.newAdmission().getPatient().getId(),
                event.releasedSourceBed().getBedNumber(),
                event.assignedTargetBed().getBedNumber(),
                event.previousAdmission().getAdmissionId(),
                event.newAdmission().getAdmissionId(),
                event.staffActor());
    }
}
