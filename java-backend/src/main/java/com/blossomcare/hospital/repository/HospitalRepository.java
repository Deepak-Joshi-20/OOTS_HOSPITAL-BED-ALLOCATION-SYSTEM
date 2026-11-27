package com.blossomcare.hospital.repository;

import com.blossomcare.hospital.Main;
import com.blossomcare.hospital.exception.EntityNotFoundException;
import com.blossomcare.hospital.factory.BedFactory;
import com.blossomcare.hospital.model.MedicalEquipment;
import com.blossomcare.hospital.model.Patient;
import com.blossomcare.hospital.model.Staff;
import com.blossomcare.hospital.model.VitalSigns;
import com.blossomcare.hospital.model.enums.AcuityLevel;
import com.blossomcare.hospital.model.enums.StaffRole;
import com.blossomcare.hospital.model.enums.WardType;
import com.blossomcare.hospital.service.AllocationService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Spring {@link Repository} managing Blossom Care's in-memory clinical state using
 * generic thread-safe {@link ConcurrentInMemoryRepository} stores, {@link BedFactory},
 * and {@link AllocationService}.
 */
@Repository
public class HospitalRepository {

    private static final List<String> ALL_WARD_IDS = List.of(
            "WARD-ICU", "WARD-CARD", "WARD-SURG", "WARD-GEN", "WARD-PED", "WARD-MAT"
    );

    private final AllocationService allocationService;
    private final BedFactory bedFactory;
    private final InMemoryCrudRepository<MedicalEquipment, String> equipmentRepository;
    private final InMemoryCrudRepository<Staff, String> staffRepository;

    @Autowired
    public HospitalRepository(AllocationService allocationService, BedFactory bedFactory) {
        this.allocationService = allocationService;
        this.bedFactory = bedFactory;
        this.equipmentRepository = new ConcurrentInMemoryRepository<>();
        this.staffRepository = new ConcurrentInMemoryRepository<>();
    }

    public HospitalRepository() {
        this(new AllocationService(), new BedFactory());
        seedInitialHospitalState();
    }

    @PostConstruct
    public void seedInitialHospitalState() {
        if (!allocationService.getAllWards().isEmpty()) {
            return;
        }
        Main.seedBlossomCareHospital(allocationService, bedFactory);

        // Seed Waiting-List Triage Patients for immediate REST API & UI workflows
        LocalDateTime triageBase = LocalDateTime.of(2026, 11, 1, 8, 15);
        allocationService.registerPatientForAdmission(
                new Patient(
                        "PAT-102", "Harold Chen-Sterling", 69, "Male", "B+",
                        "Acute Respiratory Distress & Hypoxemia",
                        AcuityLevel.CRITICAL, WardType.ICU, true, true,
                        "Dr. Elena Vance", "+1 (555) 234-8891",
                        "Requires ICU ventilator and isolation suite.",
                        new VitalSigns(122, 90, "94/60", 38.4)
                ),
                triageBase, false, "", "Admissions Triage"
        );
        allocationService.registerPatientForAdmission(
                new Patient(
                        "PAT-103", "Miriam Goldstein", 74, "Female", "A+",
                        "Unstable Angina Requiring Continuous Telemetry",
                        AcuityLevel.HIGH, WardType.CARDIAC, false, false,
                        "Dr. Julian Sterling", "+1 (555) 391-7742",
                        "Continuous 12-lead cardiac telemetry requested.",
                        new VitalSigns(104, 95, "152/92", 37.0)
                ),
                triageBase.plusMinutes(10), false, "", "Admissions Triage"
        );
        allocationService.registerPatientForAdmission(
                new Patient(
                        "PAT-104", "Devon Brooks", 41, "Male", "O+",
                        "Post-Laparoscopic Appendectomy Observation",
                        AcuityLevel.MODERATE, WardType.SURGICAL, false, false,
                        "Dr. Sophia Al-Mansoor", "+1 (555) 602-3310",
                        "Routine post-operative surgical recovery.",
                        new VitalSigns(82, 98, "124/80", 37.1)
                ),
                triageBase.plusMinutes(20), false, "", "Admissions Triage"
        );

        // Seed Hospital Medical Equipment
        registerEquipment(new MedicalEquipment(
                "EQ-01", "BLC-VENT-01", "Hamilton G5 Mechanical Ventilator",
                "Life Support", "WARD-ICU", "Intensive Care Unit (ICU)",
                MedicalEquipment.AvailabilityStatus.IN_USE,
                MedicalEquipment.EquipmentCondition.EXCELLENT,
                LocalDate.of(2026, 9, 14), LocalDate.of(2027, 3, 14), "SN-HG5-88210"
        ));
        registerEquipment(new MedicalEquipment(
                "EQ-02", "BLC-VENT-02", "Hamilton G5 Mechanical Ventilator",
                "Life Support", "WARD-ICU", "Intensive Care Unit (ICU)",
                MedicalEquipment.AvailabilityStatus.AVAILABLE,
                MedicalEquipment.EquipmentCondition.EXCELLENT,
                LocalDate.of(2026, 10, 2), LocalDate.of(2027, 4, 2), "SN-HG5-88211"
        ));
        registerEquipment(new MedicalEquipment(
                "EQ-03", "BLC-MON-04", "Philips IntelliVue MX800 Bedside Monitor",
                "Patient Monitoring", "WARD-CARD", "Cardiac & Telemetry Ward",
                MedicalEquipment.AvailabilityStatus.IN_USE,
                MedicalEquipment.EquipmentCondition.GOOD,
                LocalDate.of(2026, 8, 19), LocalDate.of(2027, 2, 19), "SN-MX8-44109"
        ));
        registerEquipment(new MedicalEquipment(
                "EQ-04", "BLC-IMG-02", "GE Optima XR240amx Portable Digital X-Ray",
                "Diagnostic Imaging", "WARD-SURG", "Surgical Recovery Ward",
                MedicalEquipment.AvailabilityStatus.UNDER_MAINTENANCE,
                MedicalEquipment.EquipmentCondition.NEEDS_CALIBRATION,
                LocalDate.of(2026, 5, 10), LocalDate.of(2026, 11, 5), "SN-GEX-19042"
        ));

        // Seed Hospital Staff Accounts with Assigned Wards & Shifts (RBAC + Ward Scope)
        registerStaff(new Staff(
                "STF-101", "Dr. Elena Vance", "admin@aurelia-hospital.org",
                StaffRole.ADMINISTRATOR, "Clinical Operations",
                "Chief Medical Operations Officer",
                "Full Campus Command (24/7)",
                ALL_WARD_IDS,
                true
        ));
        registerStaff(new Staff(
                "STF-102", "Marcus Thorne", "admissions@aurelia-hospital.org",
                StaffRole.ADMISSION_STAFF, "Patient Intake & Triage",
                "Senior Admissions Coordinator",
                "Day Shift (07:00 – 19:00)",
                List.of("WARD-ICU", "WARD-CARD", "WARD-SURG", "WARD-GEN"),
                true
        ));
        registerStaff(new Staff(
                "STF-103", "Nurse Priya Kapoor", "ward@aurelia-hospital.org",
                StaffRole.WARD_STAFF, "Inpatient Nursing",
                "Charge Nurse — Critical Care",
                "Night Shift (19:00 – 07:00)",
                List.of("WARD-ICU"),
                true
        ));
        registerStaff(new Staff(
                "STF-104", "Hannah Abbott", "hannah.abbott@aurelia-hospital.org",
                StaffRole.ADMINISTRATOR, "Hospital Administration",
                "Director of Bed Capacity",
                "Full Campus Command (24/7)",
                ALL_WARD_IDS,
                true
        ));
        registerStaff(new Staff(
                "STF-105", "Liam O'Connor", "liam.oconnor@aurelia-hospital.org",
                StaffRole.ADMISSION_STAFF, "Emergency Triage",
                "Triage Intake Officer",
                "Evening Shift (13:00 – 01:00)",
                List.of("WARD-PED", "WARD-MAT", "WARD-GEN"),
                true
        ));
        registerStaff(new Staff(
                "STF-106", "Nurse Daniel Carter", "daniel.carter@aurelia-hospital.org",
                StaffRole.WARD_STAFF, "Cardiac Telemetry",
                "Telemetry & Recovery Nurse",
                "Day Shift (07:00 – 19:00)",
                List.of("WARD-CARD", "WARD-SURG"),
                true
        ));
    }

    public AllocationService getAllocationService() {
        return allocationService;
    }

    public MedicalEquipment registerEquipment(MedicalEquipment equipment) {
        return equipmentRepository.save(equipment.getId(), equipment);
    }

    public List<MedicalEquipment> findAllEquipment() {
        return equipmentRepository.findAll();
    }

    public Optional<MedicalEquipment> findEquipmentById(String id) {
        return equipmentRepository.findById(id);
    }

    public MedicalEquipment updateEquipmentStatus(
            String id,
            MedicalEquipment.AvailabilityStatus availability,
            MedicalEquipment.EquipmentCondition condition
    ) {
        if (id == null || id.isBlank()) {
            throw new EntityNotFoundException("MedicalEquipment", String.valueOf(id));
        }
        MedicalEquipment item = equipmentRepository.findById(id.trim())
                .orElseThrow(() -> new EntityNotFoundException("MedicalEquipment", id));
        if (availability != null) {
            item.setAvailability(availability);
        }
        if (condition != null) {
            item.setCondition(condition);
        }
        allocationService.recordAudit(
                "Equipment Status Updated",
                "Equipment",
                "Biomedical API",
                String.format("Updated %s (%s) to Availability=%s, Condition=%s.",
                        item.getName(), item.getAssetTag(), item.getAvailability(), item.getCondition())
        );
        return item;
    }

    public Staff registerStaff(Staff staff) {
        return staffRepository.save(staff.getId(), staff);
    }

    public List<Staff> findAllStaff() {
        return staffRepository.findAll();
    }

    public Staff findStaffById(String staffId) {
        if (staffId == null || staffId.isBlank()) {
            throw new EntityNotFoundException("Staff", String.valueOf(staffId));
        }
        return staffRepository.findById(staffId.trim())
                .orElseThrow(() -> new EntityNotFoundException("Staff", staffId));
    }

    public Staff updateStaffWardAssignments(String staffId, Set<String> wardIds, String shift, String actor) {
        Staff staff = findStaffById(staffId);
        if (staff.getRole() != StaffRole.ADMINISTRATOR && wardIds != null) {
            for (String wardId : wardIds) {
                allocationService.getWardById(wardId);
            }
            staff.setAssignedWardIds(wardIds);
        }
        if (shift != null && !shift.isBlank()) {
            staff.setAssignedShift(shift);
        }
        allocationService.recordAudit(
                "Staff Ward Scope Updated",
                "StaffRBAC",
                actor != null ? actor : "Administrator",
                String.format("Updated %s (%s) ward assignments to %s (%s).",
                        staff.getName(), staff.getRole().getDisplayName(),
                        staff.getAssignedWardIds(), staff.getAssignedShift())
        );
        return staff;
    }
}
