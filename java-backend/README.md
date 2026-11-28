# Blossom Care — Intelligent Hospital Bed Allocation System (Spring Boot 3 & Advanced Java 17 Backend)

**Course:** Object Oriented Techniques using Java (`CCSE0355`)  
**Team:** G-66  
**Live Website:** [https://blossom-care-hospital.netlify.app/](https://blossom-care-hospital.netlify.app/)  
**GitHub Repository:** [https://github.com/Deepak-Joshi-20/OOTS_HOSPITAL-BED-ALLOCATION-SYSTEM](https://github.com/Deepak-Joshi-20/OOTS_HOSPITAL-BED-ALLOCATION-SYSTEM)

---

## 1. Architecture Overview

This directory (`java-backend/`) contains the **Spring Boot 3 (Java 17)** backend and advanced object-oriented domain engine for the **Blossom Care — Intelligent Hospital Bed Allocation System**.

```text
React + TypeScript Frontend (Vite SPA / static bundle in src/main/resources/static/)
                     |
                     | HTTP REST API (/api/v1/*)
                     v
Spring Boot 3 Web Layer (@RestController, Jakarta @Valid, @RestControllerAdvice)
                     |
                     | Spring IoC + AOP (@ClinicalAudit) + Events (Observer Pattern)
                     v
OOP Allocation Engine (Abstract Bed -> ICUBed/GeneralBed, BedAllocationPolicy, BedFactory)
                     |
                     v
Thread-Safe Generic In-Memory Repositories (ConcurrentInMemoryRepository<T, ID> + ReentrantReadWriteLock)
```

---

## 2. Advanced Java & Spring Boot Concepts Demonstrated

| Concept / Pattern | Implementation in `com.blossomcare.hospital` |
| :--- | :--- |
| **Spring Boot 3 & Dependency Injection** | `BlossomCareHospitalApplication`, `@Service`, `@Repository`, `@Component`, `@RestController` |
| **Aspect-Oriented Programming (AOP)** | `@ClinicalAudit` custom annotation + `ClinicalAuditAspect` (`@Around` telemetry & latency tracing) |
| **Observer / Domain Events** | `ApplicationEventPublisher` emitting Java 17 records (`BedAllocatedEvent`, `PatientDischargedEvent`) to `ClinicalAuditEventListener` (`@EventListener`) |
| **Global Exception Handling** | `@RestControllerAdvice` (`GlobalExceptionHandler`) + `@ExceptionHandler` mapping custom exceptions & `MethodArgumentNotValidException` to `ApiErrorResponse` records |
| **Jakarta Bean Validation** | `@Valid`, `@NotBlank`, `@NotNull`, `@Min`, `@Max` on REST request DTOs (`PatientRegistrationDto`, `AllocationRequestDto`, `DischargeRequestDto`) |
| **Abstraction, Inheritance & Polymorphism** | Abstract `Bed` class extended by `ICUBed` and `GeneralBed`, plus overloaded `allocateBed(...)` / `dischargePatient(...)` methods |
| **Strategy Pattern (Multi-Bean)** | `BedAllocationPolicy` interface with Spring-injected `Map<String, BedAllocationPolicy>`: `@Primary` `ClinicalBedAllocationPolicy` (`clinical`), `StrictSpecialtyAllocationPolicy` (`strict`), and `EmergencySurgeAllocationPolicy` (`surge`) |
| **Factory Method Pattern** | `BedFactory` (`@Component`) instantiating specialized `ICUBed` or `GeneralBed` subtypes |
| **Java Generics & Concurrency** | `InMemoryCrudRepository<T, ID>` and `ConcurrentInMemoryRepository<T, ID>` using `ReentrantReadWriteLock`, `CopyOnWriteArrayList`, `AtomicLong`, and Java Streams (`Collectors.groupingBy`) |
| **Java 17 Records & Pattern Matching** | Immutable `record` DTOs/events (`ApiErrorResponse`, `HealthStatusResponse`, `BedAllocatedEvent`, `PatientDischargedEvent`, `PatientTransferredEvent`) & `instanceof` pattern matching in `ResponseMapper` |
| **Ward-Scoped RBAC** | `StaffRole.Permission` combined with per-staff `assignedWardIds` & `assignedShift` checks in `Staff` and `AllocationService` |
| **OpenAPI 3 & Swagger UI** | `springdoc-openapi-starter-webmvc-ui` + `OpenApiConfig` exposing interactive docs at `/swagger-ui.html` and `/v3/api-docs` |

---

## 3. UML Allocation & Transfer Sequence Diagram

```mermaid
sequenceDiagram
    actor Staff as Admission / Admin Staff
    participant API as AllocationController
    participant AOP as ClinicalAuditAspect
    participant Svc as AllocationService
    participant Policy as BedAllocationPolicy (clinical/strict/surge)
    participant Evt as ClinicalAuditEventListener

    Staff->>API: POST /api/v1/allocations {patientId, bedId, policyMode}
    API->>AOP: allocateBed(...)
    AOP->>Svc: acquire writeLock & verify ward RBAC
    Svc->>Policy: canAllocate() & evaluateCompatibilityScore()
    Policy-->>Svc: suitability score / approval
    Svc->>Evt: publish BedAllocatedEvent
    Svc-->>API: Admission (Active)
    API-->>Staff: 201 Created

    Staff->>API: POST /api/v1/allocations/transfer {patientId, targetBedId}
    API->>Svc: transferPatientBed(...)
    Svc->>Svc: release source bed (CLEANING), assign target bed (OCCUPIED)
    Svc->>Evt: publish PatientTransferredEvent
    Svc-->>API: New Admission (Active, prior -> Transferred)
    API-->>Staff: 201 Created
```

---

## 4. REST API Endpoints (`/api/v1` & Swagger UI)

- **Swagger UI:** [`http://localhost:8080/swagger-ui.html`](http://localhost:8080/swagger-ui.html)
- **OpenAPI 3 Spec:** [`http://localhost:8080/v3/api-docs`](http://localhost:8080/v3/api-docs)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/v1/health` | Spring Boot 3 runtime & embedded Tomcat health telemetry |
| `GET` | `/api/v1/patients` | List all registered patients |
| `GET` | `/api/v1/patients/{id}` | Retrieve a patient by ID (`404` if missing) |
| `POST` | `/api/v1/patients` | Register a patient with Jakarta Bean Validation & enqueue by priority |
| `GET` | `/api/v1/beds` | List all hospital beds across all wards |
| `GET` | `/api/v1/beds/recommendations/{patientId}?policy=...` | Rank available beds using `clinical`, `strict`, or `surge` strategy |
| `POST` | `/api/v1/beds/{bedId}/sanitize` | Complete sanitization on a `CLEANING` bed and mark `AVAILABLE` |
| `POST/PATCH/PUT` | `/api/v1/beds/{bedId}/status` | Update operational status (`AVAILABLE`, `CLEANING`, `MAINTENANCE`) |
| `GET` | `/api/v1/wards` | List all hospital wards and occupancy metrics |
| `GET` | `/api/v1/wards/{id}` | Retrieve a ward by ID (`404` if missing) |
| `GET` | `/api/v1/occupancy-report` | Hospital-wide and ward-level occupancy summary |
| `GET` | `/api/v1/waiting-list` | Priority-ordered waiting list (score desc + FIFO tie-breaker) |
| `GET` | `/api/v1/allocations/policies` | List available Spring `BedAllocationPolicy` strategy beans |
| `POST` | `/api/v1/allocations` | Allocate a bed (`policyMode`, `staffOverride` & ward-scoped `staffId` RBAC) |
| `POST` | `/api/v1/allocations/next-priority?policy=...` | Automatically allocate optimal bed to highest-priority waiting patient |
| `POST` | `/api/v1/allocations/transfer` | Transfer an admitted patient between beds/wards (`Cleaning` + `Transferred` state) |
| `GET` | `/api/v1/admissions` | List all inpatient admission records (`Active`, `Transferred`, `Discharged`) |
| `GET` | `/api/v1/discharges` | List all completed patient discharge records |
| `POST` | `/api/v1/discharges` | Discharge an admitted patient and release their bed |
| `GET` | `/api/v1/equipment` | List medical equipment assets and calibration status |
| `POST/PATCH/PUT` | `/api/v1/equipment/{id}/status` | Update equipment availability and condition |
| `GET` | `/api/v1/staff` | List hospital staff accounts, RBAC permissions, shifts & assigned wards |
| `POST/PATCH/PUT` | `/api/v1/staff/{id}/wards` | Update a staff member's assigned hospital wards & shift |
| `GET` | `/api/v1/audit-logs` | Retrieve clinical and administrative audit log entries |

---

## 5. How to Build, Test, and Run (Java 17+ & Maven Wrapper)

```bash
cd java-backend
./mvnw test
./mvnw spring-boot:run
```

> **Academic Disclaimer:** The Blossom Care allocation model and in-memory demonstration data are academic simulations built for **CCSE0355 (Object Oriented Techniques using Java)** and do not integrate with real hospital systems or provide production medical triage.
