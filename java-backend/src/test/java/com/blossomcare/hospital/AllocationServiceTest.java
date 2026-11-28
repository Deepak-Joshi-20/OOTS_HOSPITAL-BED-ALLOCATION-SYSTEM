package com.blossomcare.hospital;

import com.blossomcare.hospital.exception.BedUnavailableException;
import com.blossomcare.hospital.exception.EntityNotFoundException;
import com.blossomcare.hospital.exception.InvalidAllocationRequestException;
import com.blossomcare.hospital.exception.UnauthorizedStaffActionException;
import com.blossomcare.hospital.factory.BedFactory;
import com.blossomcare.hospital.model.Admission;
import com.blossomcare.hospital.model.Bed;
import com.blossomcare.hospital.model.DischargeRecord;
import com.blossomcare.hospital.model.GeneralBed;
import com.blossomcare.hospital.model.ICUBed;
import com.blossomcare.hospital.model.Patient;
import com.blossomcare.hospital.model.Staff;
import com.blossomcare.hospital.model.VitalSigns;
import com.blossomcare.hospital.model.Ward;
import com.blossomcare.hospital.model.enums.AcuityLevel;
import com.blossomcare.hospital.model.enums.BedStatus;
import com.blossomcare.hospital.model.enums.DischargeOutcome;
import com.blossomcare.hospital.model.enums.PatientStatus;
import com.blossomcare.hospital.model.enums.StaffRole;
import com.blossomcare.hospital.model.enums.WardType;
import com.blossomcare.hospital.service.AllocationService;
import com.blossomcare.hospital.service.OccupancyReport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JUnit 5 Automated Unit Test Suite for the Blossom Care Hospital Bed Allocation System.
 *
 * <p>Verifies Core &amp; Advanced Object-Oriented Java concepts:</p>
 * <ol>
 *   <li>Patient creation, priority scoring, and encapsulation validation</li>
 *   <li>Bed creation ({@link GeneralBed} and {@link ICUBed} inheritance, polymorphism &amp; {@link BedFactory})</li>
 *   <li>Ward assignment and capacity aggregation</li>
 *   <li>Successful bed allocation and state transitions</li>
 *   <li>Attempted allocation of occupied/cleaning/maintenance beds ({@link BedUnavailableException})</li>
 *   <li>ICU suitability enforcement and 50/25/20 compatibility scoring</li>
 *   <li>Invalid allocation requests ({@link InvalidAllocationRequestException})</li>
 *   <li>Priority-based patient selection and FIFO arrival tie-breaking</li>
 *   <li>Role-based AND ward-scoped RBAC authorization ({@link UnauthorizedStaffActionException})</li>
 *   <li>Patient discharge, bed release ({@code CLEANING} vs {@code AVAILABLE}), and occupancy reporting</li>
 * </ol>
 */
class AllocationServiceTest {

    @Test
    @DisplayName("01. Patient Creation, Priority Score Calculation & Encapsulation Validation")
    void test01_patientCreationAndValidation() {
        Patient criticalPatient = new Patient(
                "PAT-001", "Gaurav Bansal", 69, "Male", "B+",
                "Septic Shock", AcuityLevel.CRITICAL, WardType.ICU,
                true, true, "Dr. Elena Vance", "555-0101", "Urgent ICU",
                new VitalSigns(128, 89, "88/54", 39.2)
        );

        assertEquals("PAT-001", criticalPatient.getId());
        assertEquals(PatientStatus.WAITING, criticalPatient.getStatus());
        assertTrue(criticalPatient.requiresIntensiveCare());
        assertEquals(99, criticalPatient.getPriorityScore());

        assertThrows(IllegalArgumentException.class, () ->
                new Patient("PAT-BAD", "", 40, "Female", "Flu", AcuityLevel.STABLE, WardType.GENERAL, false, false));
        assertThrows(IllegalArgumentException.class, () ->
                new Patient("PAT-BAD2", "Jane Doe", -5, "Female", "Flu", AcuityLevel.STABLE, WardType.GENERAL, false, false));
        assertThrows(IllegalArgumentException.class, () ->
                new VitalSigns(400, 98, "120/80", 37.0));
    }

    @Test
    @DisplayName("02. Bed Creation, BedFactory & Polymorphic Behavior (ICUBed vs GeneralBed)")
    void test02_bedCreationAndPolymorphism() {
        BedFactory factory = new BedFactory();
        Ward icuWard = new Ward("WARD-ICU", "Blossom ICU", WardType.ICU, 1, "North", "Nurse Ananya", "4101", "ICU");
        Ward genWard = new Ward("WARD-GEN", "Lotus General", WardType.GENERAL, 4, "South", "Nurse Tunde", "4401", "General");

        Bed icuBed = factory.createBedForWard("BED-ICU-1", "ICU-101", icuWard, BedStatus.AVAILABLE, true, true, true);
        Bed generalBed = factory.createBedForWard("BED-GEN-1", "GEN-401", genWard, BedStatus.AVAILABLE, false, false, false);

        assertInstanceOf(ICUBed.class, icuBed);
        assertInstanceOf(GeneralBed.class, generalBed);
        assertEquals("Intensive Care Unit (ICU) Bed", icuBed.getBedCategory());
        assertEquals("General Inpatient Bed", generalBed.getBedCategory());
        assertTrue(icuBed.isHasTelemetry());

        assertThrows(IllegalArgumentException.class, () ->
                new GeneralBed("BED-BAD", "BAD-101", "WARD-ICU", "ICU", WardType.ICU, 1, BedStatus.AVAILABLE, true, false));
    }

    @Test
    @DisplayName("03. Ward Assignment, Duplicate Prevention & Capacity Aggregation")
    void test03_wardAssignmentAndAggregation() {
        Ward icuWard = new Ward("WARD-ICU", "Blossom ICU", WardType.ICU, 1, "North Wing", "Nurse Ananya", "4101", "ICU");
        ICUBed bed1 = new ICUBed("BED-1", "ICU-101", "WARD-ICU", "Blossom ICU", 1, BedStatus.AVAILABLE, true, true);
        ICUBed bed2 = new ICUBed("BED-2", "ICU-102", "WARD-ICU", "Blossom ICU", 1, BedStatus.CLEANING, true, false);

        icuWard.addBed(bed1);
        icuWard.addBed(bed2);

        assertEquals(2, icuWard.getTotalCapacity());
        assertEquals(1L, icuWard.getAvailableCount());
        assertEquals(1L, icuWard.getCleaningCount());

        GeneralBed wrongWardBed = new GeneralBed("BED-3", "GEN-401", "WARD-GEN", "General", WardType.GENERAL, 4, BedStatus.AVAILABLE, false, false);
        assertThrows(IllegalArgumentException.class, () -> icuWard.addBed(wrongWardBed));

        ICUBed duplicateBed = new ICUBed("BED-1-DUP", "ICU-101", "WARD-ICU", "Blossom ICU", 1, BedStatus.AVAILABLE, true, false);
        assertThrows(IllegalArgumentException.class, () -> icuWard.addBed(duplicateBed));
    }

    @Test
    @DisplayName("04. Successful Clinical Bed Allocation & State Transitions")
    void test04_successfulBedAllocation() {
        AllocationService service = createTestHospitalService();
        Patient cardiacPatient = new Patient(
                "PAT-201", "Neha Chawla", 74, "Female",
                "Unstable Angina", AcuityLevel.HIGH, WardType.CARDIAC, false, false
        );
        service.registerPatientForAdmission(cardiacPatient, "Nurse Wei-Lin");

        Admission admission = service.allocateBed("PAT-201", "CARD-201");

        assertNotNull(admission);
        assertEquals(PatientStatus.ADMITTED, cardiacPatient.getStatus());
        assertEquals("BED-CARD-201", cardiacPatient.getAssignedBedId());
        assertEquals(BedStatus.OCCUPIED, service.getBedByIdOrNumber("CARD-201").getStatus());
        assertEquals("PAT-201", service.getBedByIdOrNumber("CARD-201").getPatientId());
        assertEquals(0, service.getPriorityOrderedWaitingQueue().size());
    }

    @Test
    @DisplayName("05. Attempted Allocation of Occupied, Cleaning & Maintenance Beds")
    void test05_attemptedAllocationOfUnavailableBeds() {
        AllocationService service = createTestHospitalService();

        Patient p1 = new Patient("PAT-301", "Patient One", 55, "Male", "Arrhythmia", AcuityLevel.HIGH, WardType.CARDIAC, false, false);
        Patient p2 = new Patient("PAT-302", "Patient Two", 60, "Female", "Atrial Fibrillation", AcuityLevel.HIGH, WardType.CARDIAC, false, false);
        service.registerPatientForAdmission(p1, "Triage");
        service.registerPatientForAdmission(p2, "Triage");

        service.allocateBed("PAT-301", "CARD-201");
        assertThrows(BedUnavailableException.class, () -> service.allocateBed("PAT-302", "CARD-201"));

        Patient icuPatient = new Patient("PAT-303", "ICU Candidate", 68, "Male", "Respiratory Failure", AcuityLevel.CRITICAL, WardType.ICU, true, false);
        service.registerPatientForAdmission(icuPatient, "Triage");
        assertThrows(BedUnavailableException.class, () -> service.allocateBed("PAT-303", "ICU-103"));
        assertThrows(BedUnavailableException.class, () -> service.allocateBed("PAT-303", "ICU-104"));
    }

    @Test
    @DisplayName("06. ICU Suitability Enforcement & 50/25/20 Compatibility Scoring")
    void test06_icuSuitabilityEnforcementAndScoring() {
        AllocationService service = createTestHospitalService();

        Patient criticalVentIsoPatient = new Patient(
                "PAT-401", "Critical Vent Iso Patient", 70, "Male",
                "ARDS & Sepsis", AcuityLevel.CRITICAL, WardType.ICU, true, true
        );
        service.registerPatientForAdmission(criticalVentIsoPatient, "Dr. Vance");

        Bed icuFullMatch = service.getBedByIdOrNumber("ICU-101");
        Bed generalBed = service.getBedByIdOrNumber("GEN-401");

        assertTrue(icuFullMatch.isSuitableFor(criticalVentIsoPatient));
        assertFalse(generalBed.isSuitableFor(criticalVentIsoPatient));
        assertEquals(100, icuFullMatch.calculateSuitabilityScore(criticalVentIsoPatient));
        assertEquals(0, generalBed.calculateSuitabilityScore(criticalVentIsoPatient));

        assertThrows(InvalidAllocationRequestException.class, () -> service.allocateBed("PAT-401", "GEN-401"));
    }

    @Test
    @DisplayName("07. Invalid Allocation Requests (Mismatch, Blank Override Reason, Duplicate Admission)")
    void test07_invalidAllocationRequests() {
        AllocationService service = createTestHospitalService();
        Patient patient = new Patient("PAT-501", "Deepak Chauhan", 41, "Male", "Appendectomy", AcuityLevel.MODERATE, WardType.SURGICAL, false, false);
        service.registerPatientForAdmission(patient, "Nurse Wei-Lin");

        assertThrows(InvalidAllocationRequestException.class, () -> service.allocateBed("PAT-501", "GEN-401"));
        assertThrows(InvalidAllocationRequestException.class, () ->
                service.allocateBed("PAT-501", "GEN-401", "Dr. Vance", true, "   "));

        service.allocateBed("PAT-501", "SURG-301");
        assertThrows(InvalidAllocationRequestException.class, () -> service.allocateBed("PAT-501", "SURG-302"));
        assertThrows(EntityNotFoundException.class, () -> service.allocateBed("PAT-NON-EXISTENT", "SURG-302"));
    }

    @Test
    @DisplayName("08. Priority-Based Patient Selection & FIFO Arrival Tie-Breaking")
    void test08_prioritySelectionAndArrivalTieBreaking() {
        AllocationService service = createTestHospitalService();
        LocalDateTime t0 = LocalDateTime.of(2026, 11, 1, 9, 0);

        Patient firstArrivalHigh = new Patient("PAT-TIE-1", "First Arrival Cardiac", 62, "Female", "Angina", AcuityLevel.HIGH, WardType.CARDIAC, false, false);
        Patient secondArrivalHigh = new Patient("PAT-TIE-2", "Second Arrival Cardiac", 62, "Male", "Angina", AcuityLevel.HIGH, WardType.CARDIAC, false, false);
        Patient lateCritical = new Patient("PAT-CRIT-1", "Late Arrival Critical", 75, "Male", "Septic Shock", AcuityLevel.CRITICAL, WardType.ICU, true, false);

        service.registerPatientForAdmission(secondArrivalHigh, t0.plusMinutes(20), false, "", "Triage");
        service.registerPatientForAdmission(firstArrivalHigh, t0.plusMinutes(5), false, "", "Triage");
        service.registerPatientForAdmission(lateCritical, t0.plusMinutes(40), false, "", "Triage");

        List<Patient> ordered = service.getPriorityOrderedWaitingPatients();
        assertEquals("PAT-CRIT-1", ordered.get(0).getId());
        assertEquals("PAT-TIE-1", ordered.get(1).getId());
        assertEquals("PAT-TIE-2", ordered.get(2).getId());

        Optional<Admission> adm1 = service.allocateNextHighestPriorityPatient("AutoTriage");
        Optional<Admission> adm2 = service.allocateNextHighestPriorityPatient("AutoTriage");
        Optional<Admission> adm3 = service.allocateNextHighestPriorityPatient("AutoTriage");

        assertEquals("PAT-CRIT-1", adm1.orElseThrow().getPatient().getId());
        assertEquals("PAT-TIE-1", adm2.orElseThrow().getPatient().getId());
        assertEquals("PAT-TIE-2", adm3.orElseThrow().getPatient().getId());
    }

    @Test
    @DisplayName("09. Role-Based & Ward-Scoped Staff RBAC Authorization")
    void test09_staffOverrideAndWardScopedRbac() {
        AllocationService service = createTestHospitalService();
        Patient generalPatient = new Patient("PAT-601", "Amrita Sengupta", 29, "Female", "Dehydration", AcuityLevel.STABLE, WardType.GENERAL, false, false);
        service.registerPatientForAdmission(generalPatient, "Admissions");

        // 1. Ward Staff lacks ALLOCATE_BEDS & OVERRIDE_ALLOCATION_POLICY permission
        assertThrows(UnauthorizedStaffActionException.class, () ->
                service.allocateBed("PAT-601", "SURG-301", StaffRole.WARD_STAFF, "Ward Nurse", true, "Overflow boarding"));

        // 2. Admission staff assigned ONLY to WARD-GEN cannot allocate in WARD-SURG
        Staff genOnlyAdmissionOfficer = new Staff(
                "STF-105", "Kavita Deshmukh", "k.deshmukh@aurelia-hospital.org",
                StaffRole.ADMISSION_STAFF, "Emergency Triage", "Triage Officer",
                "Evening Shift", List.of("WARD-GEN"), true
        );
        assertThrows(UnauthorizedStaffActionException.class, () ->
                service.allocateBed("PAT-601", "SURG-301", genOnlyAdmissionOfficer, true, "Cross-ward overflow"));

        // 3. Administrator has full campus authority across all wards -> succeeds
        Admission overrideAdm = service.allocateBed(
                "PAT-601", "SURG-301", StaffRole.ADMINISTRATOR, "Dr. Elena Vance", true,
                "Authorized overflow placement into Surgical Ward bed SURG-301"
        );
        assertTrue(overrideAdm.isAllocatedViaOverride());
        assertEquals("BED-SURG-301", generalPatient.getAssignedBedId());
    }

    @Test
    @DisplayName("10. Patient Discharge, Bed Release & Occupancy Report")
    void test10_dischargeBedReleaseAndOccupancyReport() {
        AllocationService service = createTestHospitalService();
        Patient patient = new Patient("PAT-701", "Prakash Verma", 72, "Male", "Heart Failure", AcuityLevel.CRITICAL, WardType.ICU, true, true);
        service.registerPatientForAdmission(patient, "Dr. Vance");
        service.allocateBed("PAT-701", "ICU-101");

        OccupancyReport beforeDischarge = service.generateOccupancyReport();
        assertEquals(1, beforeDischarge.getOccupiedBeds());

        DischargeRecord record = service.dischargePatient(
                "PAT-701", DischargeOutcome.RECOVERED_HOME, BedStatus.CLEANING, "Dr. Vance", "Full recovery"
        );

        assertEquals(PatientStatus.DISCHARGED, patient.getStatus());
        assertNull(patient.getAssignedBedId());
        assertEquals(BedStatus.CLEANING, service.getBedByIdOrNumber("ICU-101").getStatus());
        assertEquals(DischargeOutcome.RECOVERED_HOME, record.getOutcome());

        service.markBedAvailableAfterCleaning("ICU-101", "Environmental Services");
        assertEquals(BedStatus.AVAILABLE, service.getBedByIdOrNumber("ICU-101").getStatus());

        OccupancyReport afterSanitization = service.generateOccupancyReport();
        assertEquals(0, afterSanitization.getOccupiedBeds());
        assertEquals(1, afterSanitization.getCompletedDischargesCount());
    }

    @Test
    @DisplayName("11. Multi-Strategy Allocation Policy (Clinical vs Strict vs Emergency Surge)")
    void test11_multiStrategyBedAllocationPolicies() {
        AllocationService service = createTestHospitalService();
        Patient surgeCandidate = new Patient(
                "PAT-STRAT-1", "Vikram Desai", 59, "Male",
                "Observation Trauma", AcuityLevel.MODERATE, WardType.SURGICAL, false, false
        );
        service.registerPatientForAdmission(surgeCandidate, "Triage");

        // Strict policy rejects cross-ward override into General Ward GEN-401
        assertThrows(InvalidAllocationRequestException.class, () ->
                service.allocateBed("PAT-STRAT-1", "GEN-401", "Dr. Vance", true, "Surge boarding", "strict"));

        // Surge policy permits controlled overflow placement into GEN-401 without manual override
        Admission surgeAdm = service.allocateBed("PAT-STRAT-1", "GEN-401", "Surge Command", false, "", "surge");
        assertEquals("BED-GEN-401", surgeAdm.getBed().getId());
        assertEquals(PatientStatus.ADMITTED, surgeCandidate.getStatus());
    }

    @Test
    @DisplayName("12. Inter-Ward Patient Bed Transfer Transitions Source Bed, Target Bed & Admission State")
    void test12_interWardPatientBedTransfer() {
        AllocationService service = createTestHospitalService();
        Patient patient = new Patient(
                "PAT-XFER-1", "Divya Nambiar", 65, "Female",
                "Post-MI Cardiac Monitoring", AcuityLevel.HIGH, WardType.CARDIAC, false, false
        );
        service.registerPatientForAdmission(patient, "Dr. Siddharth Menon");
        Admission initialAdm = service.allocateBed("PAT-XFER-1", "CARD-201");

        // Transfer from CARD-201 -> CARD-202 (isolation step-up)
        Admission transferredAdm = service.transferPatientBed(
                "PAT-XFER-1", "CARD-202", "Dr. Elena Vance",
                "Protective isolation precaution step-up", false, "clinical", BedStatus.CLEANING
        );

        assertEquals(Admission.AdmissionState.TRANSFERRED, initialAdm.getState());
        assertEquals(Admission.AdmissionState.ACTIVE, transferredAdm.getState());
        assertEquals(BedStatus.CLEANING, service.getBedByIdOrNumber("CARD-201").getStatus());
        assertNull(service.getBedByIdOrNumber("CARD-201").getPatientId());
        assertEquals(BedStatus.OCCUPIED, service.getBedByIdOrNumber("CARD-202").getStatus());
        assertEquals("PAT-XFER-1", service.getBedByIdOrNumber("CARD-202").getPatientId());
        assertEquals("BED-CARD-202", patient.getAssignedBedId());
    }

    private AllocationService createTestHospitalService() {
        AllocationService service = new AllocationService();
        BedFactory factory = new BedFactory();

        Ward icuWard = new Ward("WARD-ICU", "Blossom ICU", WardType.ICU, 1, "North", "Nurse Ananya", "4101", "ICU");
        Ward cardiacWard = new Ward("WARD-CARD", "Rosewood Cardiac", WardType.CARDIAC, 2, "East", "Nurse Wei-Lin", "4201", "Cardiac");
        Ward surgicalWard = new Ward("WARD-SURG", "Magnolia Surgical", WardType.SURGICAL, 3, "West", "Nurse Beatriz", "4301", "Surgical");
        Ward generalWard = new Ward("WARD-GEN", "Lotus General", WardType.GENERAL, 4, "South", "Nurse Tunde", "4401", "General");

        service.registerWard(icuWard);
        service.registerWard(cardiacWard);
        service.registerWard(surgicalWard);
        service.registerWard(generalWard);

        service.registerBedInWard("WARD-ICU", factory.createBedForWard("BED-ICU-101", "ICU-101", icuWard, BedStatus.AVAILABLE, true, true, true));
        service.registerBedInWard("WARD-ICU", factory.createBedForWard("BED-ICU-102", "ICU-102", icuWard, BedStatus.AVAILABLE, true, true, false));
        service.registerBedInWard("WARD-ICU", factory.createBedForWard("BED-ICU-103", "ICU-103", icuWard, BedStatus.CLEANING, true, true, false));
        service.registerBedInWard("WARD-ICU", factory.createBedForWard("BED-ICU-104", "ICU-104", icuWard, BedStatus.MAINTENANCE, false, true, false));

        service.registerBedInWard("WARD-CARD", factory.createBedForWard("BED-CARD-201", "CARD-201", cardiacWard, BedStatus.AVAILABLE, false, true, false));
        service.registerBedInWard("WARD-CARD", factory.createBedForWard("BED-CARD-202", "CARD-202", cardiacWard, BedStatus.AVAILABLE, false, true, true));

        service.registerBedInWard("WARD-SURG", factory.createBedForWard("BED-SURG-301", "SURG-301", surgicalWard, BedStatus.AVAILABLE, false, true, false));
        service.registerBedInWard("WARD-SURG", factory.createBedForWard("BED-SURG-302", "SURG-302", surgicalWard, BedStatus.AVAILABLE, false, false, false));

        service.registerBedInWard("WARD-GEN", factory.createBedForWard("BED-GEN-401", "GEN-401", generalWard, BedStatus.AVAILABLE, false, false, false));

        return service;
    }
}
