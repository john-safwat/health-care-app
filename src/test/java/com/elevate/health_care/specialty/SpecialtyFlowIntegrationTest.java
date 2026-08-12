package com.elevate.health_care.specialty;

import com.elevate.health_care.auth.entity.AppUser;
import com.elevate.health_care.auth.enums.UserRoles;
import com.elevate.health_care.auth.repository.AuthRepository;
import com.elevate.health_care.specialty.repository.SpecialtyRepository;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end specialty CRUD against a real Postgres (Testcontainers). Covers the
 * ADMIN-only write endpoints ({@code POST}/{@code PUT}/{@code DELETE /v1/specialties}):
 * create-with-Location, duplicate-name 409 (case-sensitive), rename 200, not-found
 * 404, delete 204, delete-while-referenced 409, and the ADMIN role gate (403 for a
 * patient token, 401 for no token).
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
class SpecialtyFlowIntegrationTest {

    private static final UUID NEUROLOGY_ID = UUID.fromString("11111111-1111-1111-1111-111111111103");
    private static final String CARDIOLOGY = "Cardiology";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    AuthRepository authRepository;

    @Autowired
    SpecialtyRepository specialtyRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Test
    void postSpecialty_admin_returns201_withLocation() throws Exception {
        String adminToken = adminToken("admin-create@example.com");

        MvcResult result = mockMvc.perform(post("/v1/specialties")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Radiology\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(201))
                .andExpect(jsonPath("$.data.id").isNotEmpty())
                .andExpect(jsonPath("$.data.name").value("Radiology"))
                .andExpect(header().exists("Location"))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String id = json.path("data").path("id").asText();
        assertTrue(result.getResponse().getHeader("Location").endsWith("/" + id));
    }

    @Test
    void postSpecialty_duplicateName_returns409_caseSensitive() throws Exception {
        String adminToken = adminToken("admin-dup@example.com");

        mockMvc.perform(post("/v1/specialties")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\"}".formatted(CARDIOLOGY)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));

        mockMvc.perform(post("/v1/specialties")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"cardiology\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("cardiology"));
    }

    @Test
    void putSpecialty_admin_updatesName_returns200() throws Exception {
        String adminToken = adminToken("admin-rename@example.com");
        String id = createSpecialty(adminToken, "Nephrology");

        mockMvc.perform(put("/v1/specialties/" + id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Nephrology Care\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(id))
                .andExpect(jsonPath("$.data.name").value("Nephrology Care"));

        mockMvc.perform(get("/v1/specialties")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.name == 'Nephrology Care')]").isNotEmpty());
    }

    @Test
    void putSpecialty_duplicateName_returns409() throws Exception {
        String adminToken = adminToken("admin-rename-dup@example.com");
        String id = createSpecialty(adminToken, "Oncology");

        mockMvc.perform(put("/v1/specialties/" + id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\"}".formatted(CARDIOLOGY)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));
    }

    @Test
    void putSpecialty_unknownId_returns404() throws Exception {
        String adminToken = adminToken("admin-rename-404@example.com");

        mockMvc.perform(put("/v1/specialties/" + UUID.randomUUID())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Whatever\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void deleteSpecialty_admin_returns204() throws Exception {
        String adminToken = adminToken("admin-delete@example.com");
        String id = createSpecialty(adminToken, "Pulmonology");

        mockMvc.perform(delete("/v1/specialties/" + id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/v1/specialties")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.name == 'Pulmonology')]").isEmpty());
    }

    @Test
    void deleteSpecialty_unknownId_returns404() throws Exception {
        String adminToken = adminToken("admin-delete-404@example.com");

        mockMvc.perform(delete("/v1/specialties/" + UUID.randomUUID())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void deleteSpecialty_referencedByDoctor_returns409() throws Exception {
        String doctorToken = doctorToken("dr-spec-delete@example.com");
        mockMvc.perform(put("/v1/doctors/me")
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"specialtyIds\":[\"%s\"]}".formatted(NEUROLOGY_ID)))
                .andExpect(status().isOk());

        String adminToken = adminToken("admin-delete-ref@example.com");
        mockMvc.perform(delete("/v1/specialties/" + NEUROLOGY_ID)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));
    }

    @Test
    void writeEndpoints_patientToken_returns403() throws Exception {
        String patientToken = signupPatientToken("pat-spec-403@example.com");

        mockMvc.perform(post("/v1/specialties")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hack\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(put("/v1/specialties/" + UUID.randomUUID())
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hack\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(delete("/v1/specialties/" + UUID.randomUUID())
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void writeEndpoints_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/v1/specialties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hack\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));

        mockMvc.perform(put("/v1/specialties/" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hack\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));

        mockMvc.perform(delete("/v1/specialties/" + UUID.randomUUID()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    private static int phoneSequence = 0;

    private String createSpecialty(String adminToken, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/v1/specialties")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\"}".formatted(name)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("id").asText();
    }

    private AppUser seedUser(String email, String name, UserRoles role) {
        AppUser user = new AppUser();
        user.setName(name);
        user.setEmail(email);
        user.setPhone("0210%08d".formatted(++phoneSequence));
        user.setPassword(passwordEncoder.encode("StrongPass123!"));
        user.setRoles(new HashSet<>(Set.of(role)));
        return authRepository.saveAndFlush(user);
    }

    private String adminToken(String email) {
        seedUser(email, "Admin", UserRoles.ADMIN);
        return loginUnchecked(email);
    }

    private String doctorToken(String email) {
        seedUser(email, "Doctor", UserRoles.DOCTOR);
        return loginUnchecked(email);
    }

    private String loginUnchecked(String email) {
        try {
            return login(email);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String login(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"StrongPass123!"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("accessToken").asText();
    }

    private String signupPatientToken(String email) throws Exception {
        String phone = "0110%08d".formatted(++phoneSequence);
        MvcResult result = mockMvc.perform(post("/v1/auth/signup")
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
