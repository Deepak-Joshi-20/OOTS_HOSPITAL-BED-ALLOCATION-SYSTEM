# Blossom Care — Intelligent Hospital Bed Allocation System

[![Blossom Care CI](https://github.com/Deepak-Joshi-20/OOTS_HOSPITAL-BED-ALLOCATION-SYSTEM/actions/workflows/ci.yml/badge.svg)](https://github.com/Deepak-Joshi-20/OOTS_HOSPITAL-BED-ALLOCATION-SYSTEM/actions/workflows/ci.yml)

**Course:** Object Oriented Techniques using Java (`CCSE0355`)  
**Team:** G-66  
**Live Website:** [https://blossom-care-hospital.netlify.app/](https://blossom-care-hospital.netlify.app/)  
**GitHub Repository:** [https://github.com/Deepak-Joshi-20/OOTS_HOSPITAL-BED-ALLOCATION-SYSTEM](https://github.com/Deepak-Joshi-20/OOTS_HOSPITAL-BED-ALLOCATION-SYSTEM)

---

## 1. Project Overview

**Blossom Care — Intelligent Hospital Bed Allocation System** is an academic healthcare operations platform combining:

1. **Interactive React + TypeScript Frontend (`src/`)**: A dual-theme (**Blossom Care** & **Arctic Bloom**) hospital bed allocation, clinical triage, inter-ward transfer, and ward-scoped Role-Based Access Control (RBAC) web application.
2. **Spring Boot 3 & Advanced Java 17 Backend (`java-backend/`)**: A Spring Boot 3 REST API and OOP domain engine demonstrating Encapsulation, Inheritance (`Bed` → `ICUBed`, `GeneralBed`), Polymorphism, Multi-Bean Strategy (`ClinicalBedAllocationPolicy`, `StrictSpecialtyAllocationPolicy`, `EmergencySurgeAllocationPolicy`), Factory (`BedFactory`), Observer (`BedAllocatedEvent`, `PatientDischargedEvent`, `PatientTransferredEvent`), Spring AOP (`@ClinicalAudit` + `ClinicalAuditAspect`), Java Generics (`InMemoryCrudRepository<T, ID>` with `ReentrantReadWriteLock`), Java 17 `record`s, Jakarta Bean Validation, `@RestControllerAdvice`, and interactive **Swagger / OpenAPI 3** docs.

---

## 2. Core Hospital Modules

1. **Hospital Dashboard (`/`)**: Live hospital bed occupancy, ICU critical care suite availability, general & specialty capacity, priority waiting queue / assigned ward roster, ward occupancy charts, bed status donut breakdown, 7-day ICU vs. General occupancy trend, recent admissions/discharges, and interactive biomedical equipment telemetry chart.
2. **Patient Management (`/patients`)**: Inpatient & waiting patient directory (scoped to assigned wards for ward staff), new patient registration, patient record editing, vital signs, and visit history.
3. **Bed Management (`/beds`)**: Interactive hospital bed floor grid across assigned wards with ventilator, telemetry, and isolation badges, cleaning/maintenance transitions, and **Inter-Ward Bed Transfer** (step-down or acuity escalation directly from any occupied bed).
4. **Ward Management (`/wards`)**: Live capacity, nurse-to-patient ratios, oxygen line pressure, and bed readiness across 6 clinical wards (ICU, Cardiac, Surgical, General, Pediatrics, Maternity).
5. **Waiting List (`/waiting-list`)**: Priority-ordered inpatient placement queue with transparent clinical priority scores, FIFO tie-breaking, and a **Simulate Emergency Surge** intake trigger for live triage stress testing.
6. **Intelligent Bed Allocation (`/allocation`)**: Clinical decision-support workspace ranking available beds dynamically across three selectable Spring **Strategy Pattern** policies (**Clinical Balanced**, **Strict Specialty**, and **Emergency Surge**).
7. **Admissions (`/admissions`) & Discharges (`/discharges`)**: Complete inpatient placement logs (tracking `Active`, `Transferred`, and `Completed` states) and one-click discharge processing with automatic bed sanitization queueing.
8. **Clinical Operations (`/equipment`, `/alerts`, `/doctors`, `/appointments`, `/departments`, `/billing`)**: Medical equipment inventory and service alerts, clinical alerts, specialist doctors, outpatient appointment scheduling, hospital departments, and patient billing.
9. **Governance & RBAC (`/analytics`, `/audit-logs`, `/staff`, `/settings`)**: Utilization charts, CSV export, ward- and shift-scoped Role-Based Access Control (`Administrator`, `Admission Staff`, `Ward Staff`), and theme switching.

---

## 3. OOP Architecture (UML Class Diagram)

```mermaid
classDiagram
    class Bed {
        <<abstract>>
        -String id
        -String bedNumber
        -String wardId
        -BedStatus status
        -boolean hasVentilator
        -boolean isolationCapable
        +isSuitableFor(Patient)* boolean
        +calculateSuitabilityScore(Patient)* int
        +assignPatient(String) void
        +releaseBed(BedStatus) void
    }
    class ICUBed {
        +isSuitableFor(Patient) boolean
        +calculateSuitabilityScore(Patient) int
    }
    class GeneralBed {
        +isSuitableFor(Patient) boolean
        +calculateSuitabilityScore(Patient) int
    }
    class BedFactory {
        +createBedForWard(...) Bed
    }
    class BedAllocationPolicy {
        <<interface>>
        +canAllocate(Patient, Bed, boolean) boolean
        +evaluateCompatibilityScore(Patient, Bed) int
        +rankAvailableBedsForPatient(Patient, List~Bed~) List~Bed~
    }
    class ClinicalBedAllocationPolicy
    class StrictSpecialtyAllocationPolicy
    class EmergencySurgeAllocationPolicy
    class AllocationService {
        -ReentrantReadWriteLock rwLock
        +allocateBed(...) Admission
        +transferPatientBed(...) Admission
        +dischargePatient(...) DischargeRecord
    }

    Bed <|-- ICUBed
    Bed <|-- GeneralBed
    BedFactory ..> Bed : instantiates
    BedAllocationPolicy <|.. ClinicalBedAllocationPolicy
    BedAllocationPolicy <|.. StrictSpecialtyAllocationPolicy
    BedAllocationPolicy <|.. EmergencySurgeAllocationPolicy
    AllocationService --> BedAllocationPolicy : delegates strategy
    AllocationService --> Bed : manages lifecycle
```

---

## 4. Running the Frontend (React + TypeScript + Vite)

```bash
npm install
npm run dev
```

Build and type-check for production (deployed directly on Netlify, or bundled into `java-backend/src/main/resources/static/` for Spring Boot):

```bash
npm run lint
npm run build
```

---

## 5. Building, Testing & Running the Spring Boot 3 Backend (`java-backend/`)

See [`java-backend/README.md`](./java-backend/README.md) for complete documentation of the Spring Boot architecture, UML sequence diagrams, OpenAPI Swagger documentation, REST endpoints, and test suite.

```bash
cd java-backend
./mvnw test
./mvnw spring-boot:run
```

Once running on `http://localhost:8080`, explore the live interactive API docs via Swagger UI:
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI 3 JSON:** `http://localhost:8080/v3/api-docs`

---

## 6. Academic Disclaimer

Blossom Care is an academic software project developed for **CCSE0355 — Object Oriented Techniques using Java**. All patient identities, clinical metrics, and equipment telemetry are fictional demonstration data. The bed allocation scoring algorithm is an educational decision-support model and does not replace professional clinical judgment.
