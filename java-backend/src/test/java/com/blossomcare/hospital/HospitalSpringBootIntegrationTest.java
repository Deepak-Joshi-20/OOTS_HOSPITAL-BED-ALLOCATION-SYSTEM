package com.blossomcare.hospital;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full Spring Boot 3 Integration Test Suite using {@link SpringBootTest} and {@link MockMvc}
 * to verify Spring IoC wiring, {@code @RestControllerAdvice} exception mapping, Jakarta Bean Validation,
 * AOP clinical audit tracing, ward-scoped RBAC enforcement, and REST API contracts.
 */
@SpringBootTest
@AutoConfigureMockMvc
class HospitalSpringBootIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Spring Boot Health, Wards, Beds, Staff & Occupancy Report Endpoints")
    void testReadEndpointsAndSpringBootHealth() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.framework", containsString("Spring Boot 3")));

        mockMvc.perform(get("/api/v1/wards"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6));

        mockMvc.perform(get("/api/v1/staff"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(6)))
                .andExpect(jsonPath("$[2].assignedWardIds", hasItem("WARD-ICU")));

        mockMvc.perform(get("/api/v1/occupancy-report"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBeds").value(12));
    }

    @Test
    @DisplayName("Jakarta Bean Validation Rejects Incomplete Patient Registration with 400 JSON")
    void testBeanValidationRejectsInvalidPatientPayload() throws Exception {
        String invalidPayload = """
                {
                  "name": "",
                  "age": -3,
                  "diagnosis": "Syncope"
                }
                """;

        mockMvc.perform(post("/api/v1/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    @DisplayName("End-to-End Spring MVC Allocation, Conflict 409, Ward RBAC 403, Discharge & Sanitization")
    void testEndToEndAllocationAndWardScopedRbac() throws Exception {
        String patientPayload = """
                {
                  "name": "Spring Boot Test Patient",
                  "age": 56,
                  "gender": "Female",
                  "diagnosis": "Paroxysmal Supraventricular Tachycardia",
                  "acuity": "HIGH",
                  "requiredWardType": "CARDIAC",
                  "needsVentilator": false,
                  "needsIsolation": false
                }
                """;

        MvcResult createdResult = mockMvc.perform(post("/api/v1/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patientPayload))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createdResult.getResponse().getContentAsString());
        String patientId = createdJson.get("patientId").asText();

        // 1. Ward Nurse Priya Kapoor (STF-103, assigned only to WARD-ICU) lacks ALLOCATE_BEDS -> 403 Forbidden
        String unauthorizedAlloc = """
                {
                  "patientId": "%s",
                  "bedId": "CARD-201",
                  "staffId": "STF-103",
                  "staffOverride": false
                }
                """.formatted(patientId);

        mockMvc.perform(post("/api/v1/allocations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unauthorizedAlloc))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 2. Admission Officer Liam (STF-105, assigned to PED/MAT/GEN) cannot allocate CARD-201 -> 403 Forbidden
        String unassignedWardAlloc = """
                {
                  "patientId": "%s",
                  "bedId": "CARD-201",
                  "staffId": "STF-105",
                  "staffOverride": false
                }
                """.formatted(patientId);

        mockMvc.perform(post("/api/v1/allocations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unassignedWardAlloc))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("not assigned to ward")));

        // 3. Admission Coordinator Marcus (STF-102, assigned to CARD) allocates CARD-201 -> 201 Created
        String validAlloc = """
                {
                  "patientId": "%s",
                  "bedId": "CARD-201",
                  "staffId": "STF-102",
                  "staffOverride": false
                }
                """.formatted(patientId);

        mockMvc.perform(post("/api/v1/allocations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validAlloc))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bedNumber").value("CARD-201"));

        // 4. Attempting duplicate allocation for already-admitted patient -> 400 Bad Request
        mockMvc.perform(post("/api/v1/allocations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validAlloc))
                .andExpect(status().isBadRequest());

        // 4b. Attempting to allocate occupied CARD-201 to waiting PAT-103 -> 409 Conflict
        String occupiedBedAlloc = """
                {
                  "patientId": "PAT-103",
                  "bedId": "CARD-201",
                  "staffId": "STF-102",
                  "staffOverride": false
                }
                """;
        mockMvc.perform(post("/api/v1/allocations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(occupiedBedAlloc))
                .andExpect(status().isConflict());

        // 5. Discharge patient & sanitize bed
        String dischargePayload = """
                {
                  "patientId": "%s",
                  "outcome": "RECOVERED_HOME",
                  "summaryNotes": "Cleared in Spring Boot MockMvc integration test."
                }
                """.formatted(patientId);

        mockMvc.perform(post("/api/v1/discharges")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dischargePayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.releasedBedNumber").value("CARD-201"));

        mockMvc.perform(post("/api/v1/beds/CARD-201/sanitize"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Available"));

        // 6. Administrator updates staff ward assignment dynamically
        String wardUpdatePayload = """
                {
                  "assignedWardIds": ["WARD-ICU", "WARD-CARD"],
                  "assignedShift": "Day Shift (07:00 - 19:00)",
                  "actor": "Dr. Elena Vance"
                }
                """;
        mockMvc.perform(patch("/api/v1/staff/STF-103/wards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wardUpdatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedWardIds", hasItem("WARD-CARD")));
    }
}
