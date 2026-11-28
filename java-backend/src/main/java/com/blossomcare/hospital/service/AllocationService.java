package com.blossomcare.hospital.service;

import com.blossomcare.hospital.aspect.ClinicalAudit;
import com.blossomcare.hospital.event.BedAllocatedEvent;
import com.blossomcare.hospital.event.PatientDischargedEvent;
import com.blossomcare.hospital.event.PatientTransferredEvent;
import com.blossomcare.hospital.exception.BedUnavailableException;
import com.blossomcare.hospital.exception.EntityNotFoundException;
import com.blossomcare.hospital.exception.InvalidAllocationRequestException;
import com.blossomcare.hospital.exception.PatientNotFoundException;
import com.blossomcare.hospital.exception.UnauthorizedStaffActionException;
import com.blossomcare.hospital.exception.WardNotFoundException;
import com.blossomcare.hospital.model.Admission;
import com.blossomcare.hospital.model.AllocationRequest;
import com.blossomcare.hospital.model.AuditLogEntry;
import com.blossomcare.hospital.model.Bed;
import com.blossomcare.hospital.model.DischargeRecord;
import com.blossomcare.hospital.model.ICUBed;
import com.blossomcare.hospital.model.Patient;
import com.blossomcare.hospital.model.Staff;
import com.blossomcare.hospital.model.Ward;
import com.blossomcare.hospital.model.enums.AcuityLevel;
import com.blossomcare.hospital.model.enums.BedStatus;
import com.blossomcare.hospital.model.enums.DischargeOutcome;
import com.blossomcare.hospital.model.enums.PatientStatus;
import com.blossomcare.hospital.model.enums.StaffRole;
import com.blossomcare.hospital.model.enums.WardType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;

/**
 * Spring-managed domain service orchestrating the Intelligent Hospital Bed Allocation System
 * for the Blossom Care platform.
 *
 * <p>Advanced Java &amp; Spring Boot Techniques Demonstrated:</p>
 * <ul>
 *   <li><b>Dependency Injection &amp; Strategy Pattern</b>: Injects {@link BedAllocationPolicy}
 *       and {@link ApplicationEventPublisher} via Spring IoC.</li>
 *   <li><b>Aspect-Oriented Programming (AOP)</b>: Annotated with {@link ClinicalAudit} for
 *       transparent clinical timing and audit tracing via {@code ClinicalAuditAspect}.</li>
 *   <li><b>Observer / Domain Events</b>: Publishes {@link BedAllocatedEvent} and
 *       {@link PatientDischargedEvent} to Spring event listeners.</li>
 *   <li><b>Concurrency Control</b>: Uses {@link ReentrantReadWriteLock}, {@link CopyOnWriteArrayList},
 *       and {@link AtomicLong} for thread-safe in-memory state transitions.</li>
 *   <li><b>Polymorphism (Dynamic &amp; Static)</b>: Overloaded {@code allocateBed(...)} and
 *       {@code dischargePatient(...)} methods operating on polymorphic {@link Bed} subclasses.</li>
 *   <li><b>Ward-Scoped RBAC Enforcement</b>: Validates both {@link StaffRole.Permission} and
 *       {@link Staff#isAssignedToWard(String)} on staff-authenticated clinical mutations.</li>
 * </ul>
 */
@Service
public class AllocationService {

    private final BedAllocationPolicy allocationPolicy;
    private final Map<String, BedAllocationPolicy> policyRegistry;
    private final ApplicationEventPublisher eventPublisher;
    private final Map<String, Ward> wardsById;
    private final Map<String, Bed> bedsById;
    private final Map<String, Patient> patientsById;
    private final Map<String, AllocationRequest> waitingQueueByPatientId;
    private final List<Admission> admissions;
    private final List<DischargeRecord> dischargeRecords;
    private final List<AuditLogEntry> auditLogs;
    private final AtomicLong sequenceGenerator;
    private final ReentrantReadWriteLock rwLock;

    @Autowired
    public AllocationService(
            BedAllocationPolicy allocationPolicy,
            @Autowired(required = false) Map<String, BedAllocationPolicy> policyBeans,
            @Autowired(required = false) ApplicationEventPublisher eventPublisher
    ) {
        if (allocationPolicy == null) {
            throw new IllegalArgumentException("BedAllocationPolicy cannot be null.");
        }
        this.allocationPolicy = allocationPolicy;
        this.policyRegistry = new LinkedHashMap<>();
        if (policyBeans != null && !policyBeans.isEmpty()) {
            this.policyRegistry.putAll(policyBeans);
        } else {
            this.policyRegistry.put("clinical", allocationPolicy);
            this.policyRegistry.put("strict", new StrictSpecialtyAllocationPolicy());
            this.policyRegistry.put("surge", new EmergencySurgeAllocationPolicy());
        }
        this.eventPublisher = eventPublisher;
        this.wardsById = new LinkedHashMap<>();
        this.bedsById = new LinkedHashMap<>();
        this.patientsById = new LinkedHashMap<>();
        this.waitingQueueByPatientId = new LinkedHashMap<>();
        this.admissions = new CopyOnWriteArrayList<>();
        this.dischargeRecords = new CopyOnWriteArrayList<>();
        this.auditLogs = new CopyOnWriteArrayList<>();
        this.sequenceGenerator = new AtomicLong(1L);
        this.rwLock = new ReentrantReadWriteLock();
    }

    public AllocationService(BedAllocationPolicy allocationPolicy) {
        this(allocationPolicy, null, null);
    }

    /**
     * Default constructor initialized with all three {@link BedAllocationPolicy} strategies
     * for standalone OOP unit tests and CLI execution.
     */
    public AllocationService() {
        this(new ClinicalBedAllocationPolicy(), null, null);
    }

    public BedAllocationPolicy resolvePolicy(String policyMode) {
        AllocationPolicyMode mode = AllocationPolicyMode.fromString(policyMode);
        return policyRegistry.getOrDefault(mode.getBeanKey(), allocationPolicy);
    }

    public List<Map<String, Object>> getAvailableAllocationPolicies() {
        return List.of(AllocationPolicyMode.values()).stream()
                .map(mode -> {
                    BedAllocationPolicy bean = policyRegistry.getOrDefault(mode.getBeanKey(), allocationPolicy);
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("key", mode.getBeanKey());
                    item.put("name", mode.getDisplayName());
                    item.put("description", mode.getDescription());
                    item.put("strategyClass", bean.getClass().getSimpleName());
                    item.put("defaultPolicy", mode == AllocationPolicyMode.CLINICAL);
                    return item;
                })
                .collect(Collectors.toList());
    }

    // =========================================================================
    // 1. WARD & BED REGISTRATION
    // =========================================================================

    public Ward registerWard(Ward ward) {
        if (ward == null) {
            throw new IllegalArgumentException("Ward cannot be null.");
        }
        rwLock.writeLock().lock();
        try {
            if (wardsById.containsKey(ward.getId())) {
                throw new IllegalArgumentException("Ward with ID '" + ward.getId() + "' is already registered.");
            }
            wardsById.put(ward.getId(), ward);
            for (Bed bed : ward.getBeds()) {
                bedsById.put(bed.getId(), bed);
            }
            recordAudit("Ward Registered", "Ward", "System Admin",
                    String.format("Registered %s (%s) on Floor %d.", ward.getName(), ward.getType(), ward.getFloor()));
            return ward;
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public Bed registerBedInWard(String wardId, Bed bed) {
        rwLock.writeLock().lock();
        try {
            Ward ward = getWardById(wardId);
            if (bed == null) {
                throw new IllegalArgumentException("Bed cannot be null.");
            }
            if (bedsById.containsKey(bed.getId())) {
                throw new IllegalArgumentException("Bed with ID '" + bed.getId() + "' already exists.");
            }
            ward.addBed(bed);
            bedsById.put(bed.getId(), bed);
            return bed;
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    // =========================================================================
    // 2. PATIENT REGISTRATION & WAITING QUEUE MANAGEMENT
    // =========================================================================

    @ClinicalAudit(action = "Register Patient Admission Request")
    public AllocationRequest registerPatientForAdmission(Patient patient, String requestedByStaff) {
        return registerPatientForAdmission(patient, LocalDateTime.now(), false, "", requestedByStaff);
    }

    @ClinicalAudit(action = "Register Patient Admission Request")
    public AllocationRequest registerPatientForAdmission(
            Patient patient,
            LocalDateTime requestedAt,
            boolean staffOverride,
            String overrideReason,
            String requestedByStaff
    ) {
        if (patient == null) {
            throw new IllegalArgumentException("Patient cannot be null.");
        }
        rwLock.writeLock().lock();
        try {
            if (patientsById.containsKey(patient.getId())) {
                throw new IllegalArgumentException("Patient with ID '" + patient.getId() + "' is already registered.");
            }
            patientsById.put(patient.getId(), patient);

            long seq = sequenceGenerator.getAndIncrement();
            String reqId = String.format("REQ-%04d", seq);
            AllocationRequest request = new AllocationRequest(
                    reqId,
                    patient,
                    requestedAt,
                    seq,
                    staffOverride,
                    overrideReason,
                    requestedByStaff
            );

            if (patient.getStatus() == PatientStatus.WAITING) {
                waitingQueueByPatientId.put(patient.getId(), request);
                recordAudit(
                        "Patient Added to Waiting Queue",
                        "Admission",
                        requestedByStaff != null ? requestedByStaff : "Admissions Desk",
                        String.format("Registered %s (%s, Priority %d) requesting %s ward.",
                                patient.getName(), patient.getAcuity(), patient.getPriorityScore(), patient.getRequiredWardType())
                );
            }
            return request;
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public List<AllocationRequest> getPriorityOrderedWaitingQueue() {
        rwLock.readLock().lock();
        try {
            return PriorityCalculator.sortWaitingQueue(new ArrayList<>(waitingQueueByPatientId.values()));
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public List<Patient> getPriorityOrderedWaitingPatients() {
        return getPriorityOrderedWaitingQueue().stream()
                .map(AllocationRequest::getPatient)
                .collect(Collectors.toList());
    }

    // =========================================================================
    // 3. BED AVAILABILITY & SUITABILITY RECOMMENDATIONS
    // =========================================================================

    public List<Bed> getRecommendedBedsForPatient(String patientId) {
        return getRecommendedBedsForPatient(patientId, "clinical");
    }

    public List<Bed> getRecommendedBedsForPatient(String patientId, String policyMode) {
        rwLock.readLock().lock();
        try {
            Patient patient = getPatientById(patientId);
            BedAllocationPolicy policy = resolvePolicy(policyMode);
            return policy.rankAvailableBedsForPatient(patient, new ArrayList<>(bedsById.values()));
        } finally {
            rwLock.readLock().unlock();
        }
    }

    // =========================================================================
    // 4. BED ALLOCATION (METHOD OVERLOADING, RBAC & POLYMORPHIC VALIDATION)
    // =========================================================================

    @ClinicalAudit(action = "Standard Bed Allocation")
    public Admission allocateBed(String patientId, String bedId) {
        return allocateBed(patientId, bedId, "Clinical Triage Engine", false, "");
    }

    @ClinicalAudit(action = "Role-Authenticated Bed Allocation")
    public Admission allocateBed(
            String patientId,
            String bedId,
            StaffRole staffRole,
            String staffActor,
            boolean staffOverride,
            String overrideReason
    ) {
        if (staffRole == null || !staffRole.hasPermission(StaffRole.Permission.ALLOCATE_BEDS)) {
            throw new UnauthorizedStaffActionException(staffRole, StaffRole.Permission.ALLOCATE_BEDS);
        }
        if (staffOverride && !staffRole.hasPermission(StaffRole.Permission.OVERRIDE_ALLOCATION_POLICY)) {
            throw new UnauthorizedStaffActionException(staffRole, StaffRole.Permission.OVERRIDE_ALLOCATION_POLICY);
        }
        return allocateBed(patientId, bedId, staffActor, staffOverride, overrideReason);
    }

    /**
     * Overloaded Method #3: Staff-scoped RBAC bed allocation verifying both
     * {@link StaffRole.Permission#ALLOCATE_BEDS} AND assigned ward authorization.
     */
    @ClinicalAudit(action = "Ward-Scoped Staff Bed Allocation")
    public Admission allocateBed(
            String patientId,
            String bedId,
            Staff staffMember,
            boolean staffOverride,
            String overrideReason
    ) {
        return allocateBed(patientId, bedId, staffMember, staffOverride, overrideReason, "clinical");
    }

    @ClinicalAudit(action = "Ward-Scoped Multi-Strategy Bed Allocation")
    public Admission allocateBed(
            String patientId,
            String bedId,
            Staff staffMember,
            boolean staffOverride,
            String overrideReason,
            String policyMode
    ) {
        if (staffMember == null || !staffMember.canPerform(StaffRole.Permission.ALLOCATE_BEDS)) {
            throw new UnauthorizedStaffActionException(
                    staffMember != null ? staffMember.getRole() : null,
                    StaffRole.Permission.ALLOCATE_BEDS
            );
        }
        if (staffOverride && !staffMember.canPerform(StaffRole.Permission.OVERRIDE_ALLOCATION_POLICY)) {
            throw new UnauthorizedStaffActionException(
                    staffMember.getRole(),
                    StaffRole.Permission.OVERRIDE_ALLOCATION_POLICY
            );
        }
        rwLock.writeLock().lock();
        try {
            Bed bed = getBedByIdOrNumber(bedId);
            if (!staffMember.isAssignedToWard(bed.getWardId())) {
                throw new UnauthorizedStaffActionException(
                        staffMember.getName(),
                        staffMember.getRole(),
                        bed.getWardId(),
                        String.format("Staff member '%s' (%s) is not assigned to ward '%s' (%s) and cannot allocate bed '%s'.",
                                staffMember.getName(), staffMember.getRole().getDisplayName(),
                                bed.getWardName(), bed.getWardId(), bed.getBedNumber())
                );
            }
            return allocateBed(patientId, bedId, staffMember.getName(), staffOverride, overrideReason, policyMode);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    /**
     * Overloaded Method #4: Full bed allocation with optional clinical staff override (Clinical policy).
     */
    @ClinicalAudit(action = "Clinical Bed Allocation")
    public Admission allocateBed(
            String patientId,
            String bedId,
            String staffActor,
            boolean staffOverride,
            String overrideReason
    ) {
        return allocateBed(patientId, bedId, staffActor, staffOverride, overrideReason, "clinical");
    }

    /**
     * Overloaded Method #5: Full bed allocation selecting Strategy bean ({@code clinical}, {@code strict}, {@code surge}).
     */
    @ClinicalAudit(action = "Multi-Strategy Clinical Bed Allocation")
    public Admission allocateBed(
            String patientId,
            String bedId,
            String staffActor,
            boolean staffOverride,
            String overrideReason,
            String policyMode
    ) {
        if (patientId == null || patientId.isBlank()) {
            throw new InvalidAllocationRequestException("Patient ID cannot be null or blank.");
        }
        if (bedId == null || bedId.isBlank()) {
            throw new InvalidAllocationRequestException("Bed ID cannot be null or blank.");
        }

        BedAllocationPolicy selectedPolicy = resolvePolicy(policyMode);
        Admission admission;
        rwLock.writeLock().lock();
        try {
            Patient patient = getPatientById(patientId);
            Bed bed = getBedByIdOrNumber(bedId);
            Ward ward = getWardById(bed.getWardId());

            // 1. Validate patient admission eligibility
            if (patient.getStatus() == PatientStatus.ADMITTED) {
                throw new InvalidAllocationRequestException(
                        patient.getId(),
                        bed.getBedNumber(),
                        String.format("Patient '%s' (%s) is already admitted to bed '%s'.",
                                patient.getName(), patient.getId(), patient.getAssignedBedId())
                );
            }
            if (patient.getStatus() == PatientStatus.DISCHARGED) {
                throw new InvalidAllocationRequestException(
                        patient.getId(),
                        bed.getBedNumber(),
                        String.format("Patient '%s' (%s) has already been discharged and cannot be allocated a bed without re-admission.",
                                patient.getName(), patient.getId())
                );
            }

            // 2. Validate bed availability
            if (!bed.isAvailable()) {
                throw new BedUnavailableException(bed.getBedNumber(), bed.getStatus());
            }

            // 3. Validate override documentation
            if (staffOverride && (overrideReason == null || overrideReason.isBlank())) {
                throw new InvalidAllocationRequestException(
                        patient.getId(),
                        bed.getBedNumber(),
                        "A clinical override reason must be provided when overriding standard bed suitability rules."
                );
            }

            // 4. Validate clinical suitability via selected BedAllocationPolicy Strategy
            if (!selectedPolicy.canAllocate(patient, bed, staffOverride)) {
                String mismatchExplanation = buildSuitabilityMismatchReason(patient, bed);
                throw new InvalidAllocationRequestException(
                        patient.getId(),
                        bed.getBedNumber(),
                        mismatchExplanation
                );
            }

            // 5. Execute state transitions on Bed and Patient
            LocalDateTime now = LocalDateTime.now();
            int compatibilityScore = selectedPolicy.evaluateCompatibilityScore(patient, bed);
            bed.assignPatient(patient.getId());
            patient.markAdmitted(bed.getId(), now);
            waitingQueueByPatientId.remove(patient.getId());

            String rationale = staffOverride
                    ? String.format("STAFF OVERRIDE [%s]: %s", selectedPolicy.getPolicyMode().name(), overrideReason.trim())
                    : String.format("%s Match (Suitability Score: %d pts)", selectedPolicy.getPolicyMode().getDisplayName(), compatibilityScore);

            String admissionId = String.format("ADM-%04d", sequenceGenerator.getAndIncrement());
            admission = new Admission(
                    admissionId,
                    patient,
                    bed,
                    ward,
                    patient.getAttendingDoctor(),
                    staffActor != null ? staffActor : "Clinical Triage Engine",
                    now,
                    compatibilityScore,
                    staffOverride,
                    rationale
            );
            admissions.add(admission);

            recordAudit(
                    staffOverride ? "Bed Allocated (Staff Override)" : "Bed Allocated",
                    "Allocation",
                    staffActor != null ? staffActor : "Clinical Triage Engine",
                    String.format("Assigned %s (%s, Priority %d) to %s in %s. %s",
                            patient.getName(), patient.getAcuity(), patient.getPriorityScore(),
                            bed.getBedNumber(), ward.getName(), rationale)
            );
        } finally {
            rwLock.writeLock().unlock();
        }

        if (eventPublisher != null) {
            eventPublisher.publishEvent(new BedAllocatedEvent(admission, staffActor, staffOverride));
        }
        return admission;
    }

    @ClinicalAudit(action = "Auto-Allocate Top Priority Patient")
    public Optional<Admission> allocateNextHighestPriorityPatient(String staffActor) {
        return allocateNextHighestPriorityPatient(staffActor, "clinical");
    }

    @ClinicalAudit(action = "Multi-Strategy Auto-Allocate Top Priority Patient")
    public Optional<Admission> allocateNextHighestPriorityPatient(String staffActor, String policyMode) {
        BedAllocationPolicy selectedPolicy = resolvePolicy(policyMode);
        rwLock.writeLock().lock();
        try {
            List<AllocationRequest> orderedQueue = getPriorityOrderedWaitingQueue();
            List<Bed> allBeds = new ArrayList<>(bedsById.values());

            for (AllocationRequest request : orderedQueue) {
                Patient candidatePatient = request.getPatient();
                Optional<Bed> optimalBed = selectedPolicy.selectOptimalBed(
                        candidatePatient,
                        allBeds,
                        request.isStaffOverride()
                );
                if (optimalBed.isPresent()) {
                    Admission admission = allocateBed(
                            candidatePatient.getId(),
                            optimalBed.get().getId(),
                            staffActor,
                            request.isStaffOverride(),
                            request.getOverrideReason(),
                            policyMode
                    );
                    return Optional.of(admission);
                }
            }
            return Optional.empty();
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    // =========================================================================
    // 4B. INTER-WARD BED TRANSFER (STEP-DOWN & ACUITY ESCALATION)
    // =========================================================================

    @ClinicalAudit(action = "Ward-Scoped Inter-Ward Patient Transfer")
    public Admission transferPatientBed(
            String patientId,
            String targetBedId,
            Staff staffMember,
            String transferReason,
            boolean staffOverride,
            String policyMode,
            BedStatus sourceBedPostTransferStatus
    ) {
        if (staffMember == null || !staffMember.canPerform(StaffRole.Permission.ALLOCATE_BEDS)) {
            throw new UnauthorizedStaffActionException(
                    staffMember != null ? staffMember.getRole() : null,
                    StaffRole.Permission.ALLOCATE_BEDS
            );
        }
        if (staffOverride && !staffMember.canPerform(StaffRole.Permission.OVERRIDE_ALLOCATION_POLICY)) {
            throw new UnauthorizedStaffActionException(
                    staffMember.getRole(),
                    StaffRole.Permission.OVERRIDE_ALLOCATION_POLICY
            );
        }
        rwLock.writeLock().lock();
        try {
            Bed targetBed = getBedByIdOrNumber(targetBedId);
            if (!staffMember.isAssignedToWard(targetBed.getWardId())) {
                throw new UnauthorizedStaffActionException(
                        staffMember.getName(),
                        staffMember.getRole(),
                        targetBed.getWardId(),
                        String.format("Staff member '%s' (%s) is not assigned to destination ward '%s' (%s) and cannot transfer patient to bed '%s'.",
                                staffMember.getName(), staffMember.getRole().getDisplayName(),
                                targetBed.getWardName(), targetBed.getWardId(), targetBed.getBedNumber())
                );
            }
            return transferPatientBed(
                    patientId,
                    targetBedId,
                    staffMember.getName(),
                    transferReason,
                    staffOverride,
                    policyMode,
                    sourceBedPostTransferStatus
            );
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    @ClinicalAudit(action = "Inter-Ward Patient Bed Transfer")
    public Admission transferPatientBed(
            String patientId,
            String targetBedId,
            String staffActor,
            String transferReason,
            boolean staffOverride,
            String policyMode,
            BedStatus sourceBedPostTransferStatus
    ) {
        if (patientId == null || patientId.isBlank()) {
            throw new InvalidAllocationRequestException("Patient ID cannot be null or blank for transfer.");
        }
        if (targetBedId == null || targetBedId.isBlank()) {
            throw new InvalidAllocationRequestException("Target bed ID cannot be null or blank for transfer.");
        }
        if (sourceBedPostTransferStatus == BedStatus.OCCUPIED) {
            throw new InvalidAllocationRequestException("Released source bed status cannot remain OCCUPIED.");
        }

        BedAllocationPolicy selectedPolicy = resolvePolicy(policyMode);
        Admission previousAdmission = null;
        Admission newAdmission;
        Bed sourceBed;
        Bed targetBed;

        rwLock.writeLock().lock();
        try {
            Patient patient = getPatientById(patientId);
            if (patient.getStatus() != PatientStatus.ADMITTED || patient.getAssignedBedId() == null) {
                throw new InvalidAllocationRequestException(
                        "Cannot transfer patient '" + patient.getName() + "' (" + patient.getId()
                                + ") because they are not currently admitted to a bed."
                );
            }

            sourceBed = getBedByIdOrNumber(patient.getAssignedBedId());
            targetBed = getBedByIdOrNumber(targetBedId);

            if (sourceBed.getId().equals(targetBed.getId())) {
                throw new InvalidAllocationRequestException(
                        patient.getId(),
                        targetBed.getBedNumber(),
                        "Source bed and destination bed cannot be identical during transfer."
                );
            }

            if (!targetBed.isAvailable()) {
                throw new BedUnavailableException(targetBed.getBedNumber(), targetBed.getStatus());
            }

            if (!selectedPolicy.canAllocate(patient, targetBed, staffOverride)) {
                throw new InvalidAllocationRequestException(
                        patient.getId(),
                        targetBed.getBedNumber(),
                        buildSuitabilityMismatchReason(patient, targetBed)
                );
            }

            LocalDateTime now = LocalDateTime.now();
            Ward targetWard = getWardById(targetBed.getWardId());
            BedStatus releasedStatus = (sourceBedPostTransferStatus != null)
                    ? sourceBedPostTransferStatus
                    : BedStatus.CLEANING;

            for (Admission adm : admissions) {
                if (adm.getPatient().getId().equals(patient.getId())
                        && adm.getState() == Admission.AdmissionState.ACTIVE) {
                    adm.markTransferred(now);
                    previousAdmission = adm;
                    break;
                }
            }

            sourceBed.releaseBed(releasedStatus);
            targetBed.assignPatient(patient.getId());
            patient.markAdmitted(targetBed.getId(), now);

            int compatibilityScore = selectedPolicy.evaluateCompatibilityScore(patient, targetBed);
            String cleanReason = (transferReason == null || transferReason.isBlank())
                    ? "Clinical Step-Down / Acuity Reassignment"
                    : transferReason.trim();
            String rationale = String.format("TRANSFER [%s -> %s]: %s (Score: %d pts)",
                    sourceBed.getBedNumber(), targetBed.getBedNumber(), cleanReason, compatibilityScore);

            String newAdmissionId = String.format("ADM-%04d", sequenceGenerator.getAndIncrement());
            newAdmission = new Admission(
                    newAdmissionId,
                    patient,
                    targetBed,
                    targetWard,
                    patient.getAttendingDoctor(),
                    staffActor != null ? staffActor : "Clinical Triage Engine",
                    now,
                    compatibilityScore,
                    staffOverride,
                    rationale
            );
            admissions.add(newAdmission);

            recordAudit(
                    "Inter-Ward Bed Transfer",
                    "Allocation",
                    staffActor != null ? staffActor : "Clinical Triage Engine",
                    String.format("Transferred %s (%s) from %s (%s -> %s) to %s (%s). Reason: %s",
                            patient.getName(), patient.getId(),
                            sourceBed.getBedNumber(), sourceBed.getWardName(), releasedStatus.getDisplayName(),
                            targetBed.getBedNumber(), targetWard.getName(), cleanReason)
            );
        } finally {
            rwLock.writeLock().unlock();
        }

        if (eventPublisher != null && previousAdmission != null) {
            eventPublisher.publishEvent(new PatientTransferredEvent(
                    previousAdmission, newAdmission, sourceBed, targetBed, staffActor, transferReason));
        }
        return newAdmission;
    }

    private String buildSuitabilityMismatchReason(Patient patient, Bed bed) {
        if (patient.requiresIntensiveCare() && !(bed instanceof ICUBed)) {
            return String.format(
                    "Clinical Safety Violation: Patient '%s' (Acuity=%s, ReqWard=%s, Ventilator=%s) requires an ICUBed, "
                            + "but bed '%s' is a '%s' in %s. Provide an authorized staff override if emergency boarding is required.",
                    patient.getName(), patient.getAcuity(), patient.getRequiredWardType(),
                    patient.isNeedsVentilator(), bed.getBedNumber(), bed.getBedCategory(), bed.getWardName()
            );
        }
        if (patient.isNeedsVentilator() && !bed.isHasVentilator()) {
            return String.format(
                    "Equipment Mismatch: Patient '%s' requires mechanical ventilation, which is not available on bed '%s'.",
                    patient.getName(), bed.getBedNumber()
            );
        }
        if (patient.isNeedsIsolation() && !bed.isIsolationCapable()) {
            return String.format(
                    "Infection Control Mismatch: Patient '%s' requires negative-pressure isolation, which is not supported by bed '%s'.",
                    patient.getName(), bed.getBedNumber()
            );
        }
        return String.format(
                "Ward Specialty Mismatch: Patient '%s' requires '%s' care, but bed '%s' belongs to '%s' (%s). "
                        + "Enable staffOverride to authorize cross-ward placement.",
                patient.getName(), patient.getRequiredWardType(), bed.getBedNumber(),
                bed.getWardName(), bed.getWardType()
        );
    }

    // =========================================================================
    // 5. PATIENT DISCHARGE & BED RELEASE
    // =========================================================================

    @ClinicalAudit(action = "Discharge Patient")
    public DischargeRecord dischargePatient(
            String patientId,
            DischargeOutcome outcome,
            String dischargedBy,
            String summaryNotes
    ) {
        return dischargePatient(patientId, outcome, BedStatus.CLEANING, dischargedBy, summaryNotes);
    }

    @ClinicalAudit(action = "Discharge Patient With Custom Bed State")
    public DischargeRecord dischargePatient(
            String patientId,
            DischargeOutcome outcome,
            BedStatus postDischargeBedStatus,
            String dischargedBy,
            String summaryNotes
    ) {
        DischargeRecord record;
        rwLock.writeLock().lock();
        try {
            Patient patient = getPatientById(patientId);
            if (patient.getStatus() != PatientStatus.ADMITTED || patient.getAssignedBedId() == null) {
                throw new InvalidAllocationRequestException(
                        "Cannot discharge patient '" + patient.getName() + "' (" + patient.getId()
                                + ") because they are not currently admitted to a bed."
                );
            }
            if (postDischargeBedStatus == BedStatus.OCCUPIED) {
                throw new InvalidAllocationRequestException("Post-discharge bed status cannot be OCCUPIED.");
            }

            Bed releasedBed = getBedByIdOrNumber(patient.getAssignedBedId());
            Ward ward = getWardById(releasedBed.getWardId());
            LocalDateTime now = LocalDateTime.now();

            BedStatus targetBedStatus = (postDischargeBedStatus != null) ? postDischargeBedStatus : BedStatus.CLEANING;
            releasedBed.releaseBed(targetBedStatus);
            patient.markDischarged();

            admissions.stream()
                    .filter(adm -> adm.getPatient().getId().equals(patient.getId())
                            && adm.getState() == Admission.AdmissionState.ACTIVE)
                    .findFirst()
                    .ifPresent(adm -> adm.markCompletedOnDischarge(now));

            String dischargeId = String.format("DSC-%04d", sequenceGenerator.getAndIncrement());
            record = new DischargeRecord(
                    dischargeId,
                    patient.getId(),
                    patient.getName(),
                    releasedBed.getId(),
                    releasedBed.getBedNumber(),
                    ward.getName(),
                    dischargedBy != null ? dischargedBy : "Attending Physician",
                    now,
                    outcome != null ? outcome : DischargeOutcome.RECOVERED_HOME,
                    targetBedStatus,
                    summaryNotes
            );
            dischargeRecords.add(record);

            recordAudit(
                    "Patient Discharged & Bed Released",
                    "Discharge",
                    dischargedBy != null ? dischargedBy : "Attending Physician",
                    String.format("Discharged %s from %s (%s). Outcome: %s. Bed transitioned to %s.",
                            patient.getName(), releasedBed.getBedNumber(), ward.getName(),
                            record.getOutcome().getDisplayName(), targetBedStatus.getDisplayName())
            );
        } finally {
            rwLock.writeLock().unlock();
        }

        if (eventPublisher != null) {
            eventPublisher.publishEvent(new PatientDischargedEvent(record));
        }
        return record;
    }

    @ClinicalAudit(action = "Complete Bed Sanitization")
    public Bed markBedAvailableAfterCleaning(String bedIdOrNumber, String staffActor) {
        rwLock.writeLock().lock();
        try {
            Bed bed = getBedByIdOrNumber(bedIdOrNumber);
            bed.completeSanitization();
            recordAudit(
                    "Bed Sanitization Completed",
                    "Sanitation",
                    staffActor != null ? staffActor : "Environmental Services",
                    String.format("Bed %s (%s) sanitized and marked AVAILABLE for allocation.",
                            bed.getBedNumber(), bed.getWardName())
            );
            return bed;
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    @ClinicalAudit(action = "Update Bed Operational Status")
    public Bed updateBedOperationalStatus(String bedIdOrNumber, BedStatus newStatus, String staffActor) {
        if (newStatus == null) {
            throw new IllegalArgumentException("Bed status cannot be null.");
        }
        if (newStatus == BedStatus.OCCUPIED) {
            throw new InvalidAllocationRequestException(
                    "Cannot mark bed as OCCUPIED directly; use /api/v1/allocations to assign a patient.");
        }
        rwLock.writeLock().lock();
        try {
            Bed bed = getBedByIdOrNumber(bedIdOrNumber);
            if (newStatus == BedStatus.AVAILABLE && bed.getStatus() == BedStatus.CLEANING) {
                return markBedAvailableAfterCleaning(bedIdOrNumber, staffActor);
            }
            bed.updateOperationalStatus(newStatus);
            recordAudit(
                    "Bed Status Updated",
                    "BedStatus",
                    staffActor != null ? staffActor : "Ward Operations",
                    String.format("Updated bed %s (%s) status to %s.",
                            bed.getBedNumber(), bed.getWardName(), newStatus.getDisplayName())
            );
            return bed;
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    // =========================================================================
    // 6. REPORTING & QUERYING (JAVA STREAMS & THREAD-SAFE SNAPSHOTS)
    // =========================================================================

    public OccupancyReport generateOccupancyReport() {
        rwLock.readLock().lock();
        try {
            List<Bed> allBeds = new ArrayList<>(bedsById.values());
            Map<BedStatus, Long> statusCounts = allBeds.stream()
                    .collect(Collectors.groupingBy(Bed::getStatus, Collectors.counting()));

            int total = allBeds.size();
            int occupied = statusCounts.getOrDefault(BedStatus.OCCUPIED, 0L).intValue();
            int available = statusCounts.getOrDefault(BedStatus.AVAILABLE, 0L).intValue();
            int cleaning = statusCounts.getOrDefault(BedStatus.CLEANING, 0L).intValue();
            int maintenance = statusCounts.getOrDefault(BedStatus.MAINTENANCE, 0L).intValue();

            int totalIcu = (int) allBeds.stream().filter(b -> b.getWardType() == WardType.ICU).count();
            int availIcu = (int) allBeds.stream()
                    .filter(b -> b.getWardType() == WardType.ICU && b.getStatus() == BedStatus.AVAILABLE)
                    .count();

            int waitingCount = waitingQueueByPatientId.size();
            int criticalWaiting = (int) waitingQueueByPatientId.values().stream()
                    .filter(req -> req.getPatient().getAcuity() == AcuityLevel.CRITICAL)
                    .count();

            int activeAdmCount = (int) admissions.stream()
                    .filter(a -> a.getState() == Admission.AdmissionState.ACTIVE)
                    .count();

            List<OccupancyReport.WardSummary> wardSummaries = wardsById.values().stream()
                    .map(OccupancyReport.WardSummary::new)
                    .collect(Collectors.toList());

            return new OccupancyReport(
                    LocalDateTime.now(),
                    total,
                    occupied,
                    available,
                    cleaning,
                    maintenance,
                    totalIcu,
                    availIcu,
                    waitingCount,
                    criticalWaiting,
                    activeAdmCount,
                    dischargeRecords.size(),
                    wardSummaries
            );
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Ward getWardById(String wardId) {
        if (wardId == null || wardId.isBlank()) {
            throw new WardNotFoundException(String.valueOf(wardId));
        }
        rwLock.readLock().lock();
        try {
            Ward ward = wardsById.get(wardId.trim());
            if (ward == null) {
                throw new WardNotFoundException(wardId);
            }
            return ward;
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Bed getBedByIdOrNumber(String bedIdOrNumber) {
        if (bedIdOrNumber == null || bedIdOrNumber.isBlank()) {
            throw new EntityNotFoundException("Bed", String.valueOf(bedIdOrNumber));
        }
        rwLock.readLock().lock();
        try {
            Bed direct = bedsById.get(bedIdOrNumber.trim());
            if (direct != null) {
                return direct;
            }
            return bedsById.values().stream()
                    .filter(b -> b.getBedNumber().equalsIgnoreCase(bedIdOrNumber.trim()))
                    .findFirst()
                    .orElseThrow(() -> new EntityNotFoundException("Bed", bedIdOrNumber));
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Patient getPatientById(String patientId) {
        if (patientId == null || patientId.isBlank()) {
            throw new PatientNotFoundException(String.valueOf(patientId));
        }
        rwLock.readLock().lock();
        try {
            Patient patient = patientsById.get(patientId.trim());
            if (patient == null) {
                throw new PatientNotFoundException(patientId);
            }
            return patient;
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public List<Ward> getAllWards() {
        rwLock.readLock().lock();
        try {
            return List.copyOf(wardsById.values());
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public List<Bed> getAllBeds() {
        rwLock.readLock().lock();
        try {
            return List.copyOf(bedsById.values());
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public List<Patient> getAllPatients() {
        rwLock.readLock().lock();
        try {
            return List.copyOf(patientsById.values());
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public List<Admission> getAdmissions() {
        return Collections.unmodifiableList(new ArrayList<>(admissions));
    }

    public List<DischargeRecord> getDischargeRecords() {
        return Collections.unmodifiableList(new ArrayList<>(dischargeRecords));
    }

    public List<AuditLogEntry> getAuditLogs() {
        return Collections.unmodifiableList(new ArrayList<>(auditLogs));
    }

    public void recordAudit(String action, String category, String actor, String details) {
        String logId = String.format("AUD-%04d", sequenceGenerator.getAndIncrement());
        auditLogs.add(0, new AuditLogEntry(logId, action, category, actor, LocalDateTime.now(), details));
    }
}
