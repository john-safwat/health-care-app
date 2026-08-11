package com.elevate.health_care.patient;

import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end patient-profile flow against a real Postgres (Testcontainers).
 * Verifies the signup-triggered empty profile, the self-only GET/PUT endpoints,
 * and that {@code medical_history} is encrypted at rest (the stored value is
 * ciphertext, not the plaintext) while the API returns it in plaintext.
 */
@Testcontainers
@SpringBootTest(properties = {
        "spring.docker.compose.enabled=false",
        "jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "jwt.token.expiry.time=3600000",
        "jwt.refresh.token.expiry.time=604800000",
        "medical.history.encryption.key=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
})
@AutoConfigureMockMvc
class PatientFlowIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    void signup_createsEmptyProfileAndGetMe_returnsIt() throws Exception {
        String token = signupAndGetAccessToken("me-get@example.com");

        mockMvc.perform(get("/v1/patients/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.userId").isNotEmpty())
                .andExpect(jsonPath("$.data.name").value("Test Patient"))
                .andExpect(jsonPath("$.data.email").value("me-get@example.com"));
    }

    @Test
    void putMe_roundTripsProfileAndEncryptsMedicalHistoryAtRest() throws Exception {
        String token = signupAndGetAccessToken("me-put@example.com");
        String plaintext = "Asthma. Allergic to penicillin.";

        mockMvc.perform(put("/v1/patients/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dateOfBirth":"1990-05-20","gender":"MALE","address":"Cairo, Egypt",
                                 "insuranceProvider":"Insurance Co","policyNumber":"POL-123","medicalHistory":"%s"}
                                """.formatted(plaintext)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.dateOfBirth").value("1990-05-20"))
                .andExpect(jsonPath("$.data.gender").value("MALE"))
                .andExpect(jsonPath("$.data.address").value("Cairo, Egypt"))
                .andExpect(jsonPath("$.data.insuranceProvider").value("Insurance Co"))
                .andExpect(jsonPath("$.data.policyNumber").value("POL-123"))
                .andExpect(jsonPath("$.data.medicalHistory").value(plaintext));

        String stored = jdbcTemplate.queryForObject(
                "SELECT p.medical_history FROM patient p "
                        + "JOIN \"user\" u ON u.id = p.user_id WHERE u.email = ?",
                String.class, "me-put@example.com");
        assertThat(stored).isNotEqualTo(plaintext);
        // Wire format is base64(iv || ciphertext): decodes to > 12 (IV) bytes, never plaintext.
        byte[] decoded = Base64.getDecoder().decode(stored);
        assertThat(decoded).hasSizeGreaterThan(12);

        mockMvc.perform(get("/v1/patients/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.medicalHistory").value(plaintext));
    }

    @Test
    void putMe_omittedFields_areCleared() throws Exception {
        String token = signupAndGetAccessToken("me-clear@example.com");

        mockMvc.perform(put("/v1/patients/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dateOfBirth":"1985-01-01","medicalHistory":"Flu once"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dateOfBirth").value("1985-01-01"))
                .andExpect(jsonPath("$.data.medicalHistory").value("Flu once"))
                .andExpect(jsonPath("$.data.address").doesNotExist());

        mockMvc.perform(put("/v1/patients/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gender\":\"FEMALE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.gender").value("FEMALE"))
                .andExpect(jsonPath("$.data.medicalHistory").doesNotExist());
    }

    @Test
    void patientEndpoints_withoutToken_returns401Envelope() throws Exception {
        mockMvc.perform(get("/v1/patients/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void putMe_invalidPayload_returns400() throws Exception {
        String token = signupAndGetAccessToken("me-bad@example.com");

        mockMvc.perform(put("/v1/patients/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dateOfBirth\":\"2050-01-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    private static int phoneSequence = 0;

    private String signupAndGetAccessToken(String email) throws Exception {
        String phone = "0100%08d".formatted(++phoneSequence);
        MvcResult result = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Test Patient","email":"%s","password":"StrongPass123!","phone":"%s"}
                                """.formatted(email, phone)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("accessToken").asText();
    }
}
