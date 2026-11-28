import {
  AcuityLevel,
  AdmissionRecord,
  AllocationPolicyMode,
  BedStatus,
  DischargeRecord,
  EquipmentAvailability,
  EquipmentCondition,
  HospitalBed,
  HospitalWard,
  MedicalEquipment,
  PatientRecord,
  WaitingQueueItem,
  WardType,
} from '../types/hospital';

/**
 * HTTP REST API Client for connecting the Blossom Care React Frontend
 * to the Spring Boot 3 & Java 17 Backend (`java-backend/`).
 *
 * Supports:
 * 1. Explicit `VITE_HOSPITAL_API_URL` (e.g. `http://localhost:8080/api/v1` during Vite dev).
 * 2. Automatic same-origin `/api/v1` detection when served directly by Spring Boot's embedded Tomcat.
 * 3. Honest error & offline reporting when backend persistence is unavailable.
 */
const CONFIGURED_API_URL = (
  (import.meta as unknown as { env?: Record<string, string | undefined> }).env
    ?.VITE_HOSPITAL_API_URL || ''
).replace(/\/+$/, '');

let detectedSameOriginApi = false;

export const isJavaBackendExplicitlyConfigured = (): boolean => {
  return Boolean(CONFIGURED_API_URL);
};

export const isJavaBackendConfigured = (): boolean => {
  return Boolean(CONFIGURED_API_URL) || detectedSameOriginApi;
};

function getBaseUrl(): string {
  if (CONFIGURED_API_URL) {
    return CONFIGURED_API_URL;
  }
  return '/api/v1';
}

export type ApiFailureReason = 'unconfigured' | 'unreachable' | 'http_error';

export type ApiResult<T> =
  | { ok: true; data: T }
  | { ok: false; reason: ApiFailureReason; status?: number; message: string };

async function requestJson<T>(
  endpoint: string,
  options?: RequestInit,
  forceAttempt = false
): Promise<ApiResult<T>> {
  if (!forceAttempt && !isJavaBackendConfigured()) {
    return {
      ok: false,
      reason: 'unconfigured',
      message:
        'Spring Boot 3 backend is not connected (local demonstration session active; changes are saved in browser storage only).',
    };
  }

  try {
    const response = await fetch(`${getBaseUrl()}${endpoint}`, {
      headers: {
        'Content-Type': 'application/json',
      },
      ...options,
    });

    const contentType = response.headers.get('content-type') || '';
    const isJson = contentType.includes('application/json');

    if (!response.ok) {
      let backendMessage = `Spring Boot backend returned HTTP ${response.status}.`;
      if (isJson) {
        try {
          const errBody = (await response.json()) as {
            message?: string;
            error?: string;
          };
          if (errBody?.message) {
            backendMessage = errBody.message;
          } else if (errBody?.error) {
            backendMessage = errBody.error;
          }
        } catch {
          // Keep generic HTTP error message if error JSON cannot be parsed
        }
      }
      return {
        ok: false,
        reason: 'http_error',
        status: response.status,
        message: backendMessage,
      };
    }

    if (!isJson) {
      return {
        ok: false,
        reason: 'unreachable',
        status: response.status,
        message:
          'Spring Boot 3 backend did not return a JSON API response. Running in local browser demonstration mode.',
      };
    }

    const data = (await response.json()) as T;
    return { ok: true, data };
  } catch {
    return {
      ok: false,
      reason: 'unreachable',
      message:
        'Spring Boot 3 backend is unavailable. Ensure BlossomCareHospitalApplication is running on port 8080.',
    };
  }
}

export interface JavaHealthResponse {
  status: string;
  service: string;
  runtime: string;
  framework: string;
  server: string;
  storage: string;
  timestamp: string;
}

export interface JavaAuditLogDto {
  id: string;
  action: string;
  category: string;
  actor: string;
  timestamp: string;
  details: string;
}

export interface JavaOccupancyReportDto {
  generatedAt: string;
  totalBeds: number;
  occupiedBeds: number;
  availableBeds: number;
  cleaningBeds: number;
  maintenanceBeds: number;
  overallOccupancyPercentage: number;
  totalIcuBeds: number;
  availableIcuBeds: number;
  waitingQueueSize: number;
  criticalWaitingCount: number;
  activeAdmissionsCount: number;
  completedDischargesCount: number;
}

export const hospitalApiService = {
  async checkHealth(): Promise<ApiResult<JavaHealthResponse>> {
    const res = await requestJson<JavaHealthResponse>('/health', undefined, true);
    if (
      res.ok &&
      res.data.status === 'UP' &&
      (res.data.framework?.includes('Spring Boot') || res.data.server?.includes('Tomcat'))
    ) {
      detectedSameOriginApi = true;
      return res;
    }
    detectedSameOriginApi = false;
    if (!res.ok) {
      return res;
    }
    return {
      ok: false,
      reason: 'unreachable',
      message: 'Endpoint /api/v1/health did not identify as Blossom Care Spring Boot backend.',
    };
  },

  getPatients: () => requestJson<PatientRecord[]>('/patients'),
  getBeds: () => requestJson<HospitalBed[]>('/beds'),
  getWards: () => requestJson<HospitalWard[]>('/wards'),
  getWaitingList: () => requestJson<WaitingQueueItem[]>('/waiting-list'),
  getAdmissions: () => requestJson<AdmissionRecord[]>('/admissions'),
  getDischarges: () => requestJson<DischargeRecord[]>('/discharges'),
  getEquipment: () => requestJson<MedicalEquipment[]>('/equipment'),
  getAuditLogs: () => requestJson<JavaAuditLogDto[]>('/audit-logs'),
  getOccupancyReport: () =>
    requestJson<JavaOccupancyReportDto>('/occupancy-report'),

  registerPatient: (patient: {
    id?: string;
    name: string;
    age: number;
    gender: string;
    bloodGroup: string;
    diagnosis: string;
    acuity: AcuityLevel;
    requiredWardType: WardType;
    needsVentilator: boolean;
    needsIsolation: boolean;
    attendingPhysician: string;
    contactPhone: string;
    vitals?: PatientRecord['vitals'];
  }) =>
    requestJson<WaitingQueueItem>('/patients', {
      method: 'POST',
      body: JSON.stringify({
        id: patient.id,
        name: patient.name,
        age: patient.age,
        gender: patient.gender,
        bloodGroup: patient.bloodGroup,
        diagnosis: patient.diagnosis,
        acuity: patient.acuity,
        requiredWardType: patient.requiredWardType,
        needsVentilator: patient.needsVentilator,
        needsIsolation: patient.needsIsolation,
        attendingDoctor: patient.attendingPhysician,
        emergencyContact: patient.contactPhone,
        vitals: patient.vitals,
      }),
    }),

  getAllocationPolicies: () =>
    requestJson<
      Array<{
        key: AllocationPolicyMode;
        name: string;
        description: string;
        strategyClass: string;
        defaultPolicy: boolean;
      }>
    >('/allocations/policies'),

  getRecommendedBeds: (
    patientId: string,
    policyMode: AllocationPolicyMode = 'clinical'
  ) =>
    requestJson<HospitalBed[]>(
      `/beds/recommendations/${encodeURIComponent(patientId)}?policy=${encodeURIComponent(policyMode)}`
    ),

  allocateBed: (
    patientId: string,
    bedId: string,
    staffOverride = false,
    staffActor = 'Admissions Coordinator',
    overrideReason = '',
    policyMode: AllocationPolicyMode = 'clinical'
  ) =>
    requestJson<AdmissionRecord>('/allocations', {
      method: 'POST',
      body: JSON.stringify({
        patientId,
        bedId,
        staffActor,
        staffOverride,
        overrideReason,
        policyMode,
      }),
    }),

  transferBed: (
    patientId: string,
    targetBedId: string,
    transferReason = 'Clinical Step-Down / Acuity Reassignment',
    staffId?: string,
    staffActor = 'Admissions Coordinator',
    policyMode: AllocationPolicyMode = 'clinical'
  ) =>
    requestJson<AdmissionRecord>('/allocations/transfer', {
      method: 'POST',
      body: JSON.stringify({
        patientId,
        targetBedId,
        staffId,
        staffActor,
        transferReason,
        policyMode,
      }),
    }),

  sanitizeBed: (bedId: string) =>
    requestJson<HospitalBed>(`/beds/${encodeURIComponent(bedId)}/sanitize`, {
      method: 'POST',
    }),

  updateBedStatus: (bedId: string, status: BedStatus) =>
    requestJson<HospitalBed>(`/beds/${encodeURIComponent(bedId)}/status`, {
      method: 'POST',
      body: JSON.stringify({ status }),
    }),

  dischargePatient: (
    patientId: string,
    outcome: string,
    summaryNotes: string,
    postDischargeBedStatus: 'Cleaning' | 'Available' = 'Cleaning',
    dischargedBy = 'Ward Charge Nurse'
  ) =>
    requestJson<DischargeRecord>('/discharges', {
      method: 'POST',
      body: JSON.stringify({
        patientId,
        outcome,
        summaryNotes,
        postDischargeBedStatus,
        dischargedBy,
      }),
    }),

  updateEquipmentStatus: (
    equipmentId: string,
    availability: EquipmentAvailability,
    condition?: EquipmentCondition
  ) =>
    requestJson<MedicalEquipment>(
      `/equipment/${encodeURIComponent(equipmentId)}/status`,
      {
        method: 'POST',
        body: JSON.stringify({
          availability,
          condition: condition || undefined,
        }),
      }
    ),
};
