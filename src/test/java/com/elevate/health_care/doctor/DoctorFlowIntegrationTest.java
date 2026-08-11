package com.elevate.health_care.doctor;

import com.elevate.health_care.auth.entity.AppUser;
import com.elevate.health_care.auth.enums.UserRoles;
import com.elevate.health_care.auth.repository.AuthRepository;
import com.elevate.health_care.doctor.entity.Doctor;
import com.elevate.health_care.doctor.repository.DoctorRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end doctor flow against a real Postgres (Testcontainers). Covers the
 * self-only profile/availability endpoints (upsert + full-replace semantics and
 * the DOCTOR-role gate), the public search/browse endpoints (specialty / gender
 * / price filters, on-leave exclusion, pagination) and the reference-data
 * specialties endpoint.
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
class DoctorFlowIntegrationTest {

    private static final UUID NEUROLOGY_ID = UUID.fromString("11111111-1111-1111-1111-111111111103");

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
    DoctorRepository doctorRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Test
    void putMe_upsertsProfile_getMe_roundTrips() throws Exception {
        String token = seedDoctorToken("dr-upsert@example.com", "Dr Upsert");

        mockMvc.perform(put("/v1/doctors/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bio":"Cardiologist with 10y experience","certifications":"Board Certified",
                                 "yearsOfExperience":10,"consultationPrice":100.00,"gender":"MALE","onLeave":false,
                                 "specialtyIds":["11111111-1111-1111-1111-111111111101"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.name").value("Dr Upsert"))
                .andExpect(jsonPath("$.data.bio").value("Cardiologist with 10y experience"))
                .andExpect(jsonPath("$.data.yearsOfExperience").value(10))
                .andExpect(jsonPath("$.data.gender").value("MALE"))
                .andExpect(jsonPath("$.data.onLeave").value(false))
                .andExpect(jsonPath("$.data.specialties.length()").value(1))
                .andExpect(jsonPath("$.data.specialties[0].name").value("Cardiology"));

        mockMvc.perform(get("/v1/doctors/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("dr-upsert@example.com"))
                .andExpect(jsonPath("$.data.gender").value("MALE"))
                .andExpect(jsonPath("$.data.specialties[0].name").value("Cardiology"));
    }

    @Test
    void putMe_omittedFields_areCleared() throws Exception {
        String token = seedDoctorToken("dr-clear@example.com", "Dr Clear");

        mockMvc.perform(put("/v1/doctors/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"gender":"MALE","consultationPrice":150.00,"onLeave":true,
                                 "specialtyIds":["11111111-1111-1111-1111-111111111101"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.gender").value("MALE"));

        mockMvc.perform(put("/v1/doctors/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\":\"only bio\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bio").value("only bio"))
                .andExpect(jsonPath("$.data.gender").doesNotExist())
                .andExpect(jsonPath("$.data.consultationPrice").doesNotExist())
                .andExpect(jsonPath("$.data.specialties").isEmpty())
                .andExpect(jsonPath("$.data.onLeave").value(false));
    }

    @Test
    void doctorMeEndpoints_patientToken_returns403() throws Exception {
        String patientToken = signupPatientToken("pat-doctor403@example.com");

        mockMvc.perform(get("/v1/doctors/me")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(put("/v1/doctors/me")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(get("/v1/doctors/me/availability")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(put("/v1/doctors/me/availability")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void availability_replace_isIdempotent() throws Exception {
        String token = seedDoctorToken("dr-avail@example.com", "Dr Avail");
        mockMvc.perform(put("/v1/doctors/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/v1/doctors/me/availability")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [{"dayOfWeek":"MONDAY","startTime":"09:00","endTime":"17:00"},
                                 {"dayOfWeek":"WEDNESDAY","startTime":"09:00","endTime":"13:00"}]
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].dayOfWeek").value("MONDAY"));

        mockMvc.perform(get("/v1/doctors/me/availability")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(put("/v1/doctors/me/availability")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [{"dayOfWeek":"FRIDAY","startTime":"10:00","endTime":"14:00"}]
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/v1/doctors/me/availability")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].dayOfWeek").value("FRIDAY"));
    }

    @Test
    void availability_invalidRange_returns400() throws Exception {
        String token = seedDoctorToken("dr-badrange@example.com", "Dr Bad Range");
        mockMvc.perform(put("/v1/doctors/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/v1/doctors/me/availability")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [{"dayOfWeek":"MONDAY","startTime":"17:00","endTime":"09:00"}]
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void search_filtersBySpecialtyGenderPriceAndOnLeave() throws Exception {
        seedDoctorProfile("search-alpha@example.com", "Alpha Doc", "MALE", 100.00, false);
        seedDoctorProfile("search-beta@example.com", "Beta Doc", "FEMALE", 200.00, false);
        seedDoctorProfile("search-gamma@example.com", "Gamma Doc", "MALE", 300.00, true);

        String patientToken = signupPatientToken("pat-search@example.com");

        mockMvc.perform(get("/v1/doctors")
                        .param("specialtyId", NEUROLOGY_ID.toString())
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(2))
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[0].name").value("Alpha Doc"))
                .andExpect(jsonPath("$.data.content[1].name").value("Beta Doc"));

        mockMvc.perform(get("/v1/doctors")
                        .param("specialtyId", NEUROLOGY_ID.toString())
                        .param("gender", "MALE")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].name").value("Alpha Doc"));

        mockMvc.perform(get("/v1/doctors")
                        .param("specialtyId", NEUROLOGY_ID.toString())
                        .param("maxPrice", "150")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].name").value("Alpha Doc"));

        mockMvc.perform(get("/v1/doctors")
                        .param("specialtyId", NEUROLOGY_ID.toString())
                        .param("minPrice", "250")
                        .param("excludeOnLeave", "false")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].name").value("Gamma Doc"));

        mockMvc.perform(get("/v1/doctors")
                        .param("specialtyId", NEUROLOGY_ID.toString())
                        .param("excludeOnLeave", "false")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(3));

        mockMvc.perform(get("/v1/doctors")
                        .param("specialtyId", NEUROLOGY_ID.toString())
                        .param("size", "1")
                        .param("page", "0")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[0].name").value("Alpha Doc"));
    }

    @Test
    void getById_returnsPublicProfile_includingOnLeaveDoctor() throws Exception {
        AppUser user = seedDoctorUser("dr-public@example.com", "Dr Public", true);
        String token = login("dr-public@example.com");
        mockMvc.perform(put("/v1/doctors/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gender\":\"MALE\",\"onLeave\":true}"))
                .andExpect(status().isOk());

        Doctor doctor = doctorRepository.findByUserId(user.getId()).orElseThrow();
        String patientToken = signupPatientToken("pat-public@example.com");

        mockMvc.perform(get("/v1/doctors/" + doctor.getId())
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.name").value("Dr Public"))
                .andExpect(jsonPath("$.data.onLeave").value(true));
    }

    @Test
    void getById_unknownId_returns404() throws Exception {
        String patientToken = signupPatientToken("pat-404@example.com");

        mockMvc.perform(get("/v1/doctors/" + UUID.randomUUID())
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void doctorEndpoints_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/v1/doctors"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));

        mockMvc.perform(get("/v1/doctors/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void specialties_list_isPublicRead() throws Exception {
        String patientToken = signupPatientToken("pat-specialty@example.com");

        mockMvc.perform(get("/v1/specialties")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(10))
                .andExpect(jsonPath("$.data[0].name").value("Cardiology"));
    }

    private static int phoneSequence = 0;

    private AppUser seedDoctorUser(String email, String name, boolean onLeave) {
        AppUser user = new AppUser();
        user.setName(name);
        user.setEmail(email);
        user.setPhone("0200%08d".formatted(++phoneSequence));
        user.setPassword(passwordEncoder.encode("StrongPass123!"));
        user.setRoles(new HashSet<>(Set.of(UserRoles.DOCTOR)));
        return authRepository.saveAndFlush(user);
    }

    private String seedDoctorToken(String email, String name) {
        seedDoctorUser(email, name, false);
        return loginUnchecked(email);
    }

    private void seedDoctorProfile(String email, String name, String gender, double price, boolean onLeave) throws Exception {
        seedDoctorUser(email, name, onLeave);
        String token = loginUnchecked(email);
        mockMvc.perform(put("/v1/doctors/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"gender":"%s","consultationPrice":%s,"yearsOfExperience":5,"onLeave":%s,
                                 "specialtyIds":["%s"]}
                                """.formatted(gender, price, onLeave, NEUROLOGY_ID)))
                .andExpect(status().isOk());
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
        String phone = "0100%08d".formatted(++phoneSequence);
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
