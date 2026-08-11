package com.elevate.health_care.auth;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.elevate.health_care.common.security.RestAccessDeniedHandler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end auth flow against a real Postgres (Testcontainers) so the Flyway
 * migrations and JPA mapping are exercised, not just mocked away. Docker is
 * required to run this test. A throwaway signing key is injected via
 * {@code @SpringBootTest} properties (test-only; the real key comes from the
 * {@code JWT_SECRET} environment variable per {@code CLAUDE.md} §4).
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
class AuthFlowIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Test
    void signup_returns201WithTokens() throws Exception {
        mockMvc.perform(post("/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Test Patient","email":"patient@example.com","password":"StrongPass123!","phone":"01000000001"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(201))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.user.email").value("patient@example.com"))
                .andExpect(jsonPath("$.data.user.roles[0]").value("PATIENT"));
    }

    @Test
    void signup_duplicateEmail_returns409() throws Exception {
        String body = """
                {"name":"First","email":"dup@example.com","password":"StrongPass123!"}
                """;
        mockMvc.perform(post("/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void signup_twoBlankPhones_bothSucceed() throws Exception {
        // A blank (missing / empty / whitespace-only) phone normalizes to null in the
        // service, so two signups without a phone must both succeed — they must NOT
        // collide on the UNIQUE phone column (which would surface a false 409).
        mockMvc.perform(post("/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"No Phone A","email":"nophone-a@example.com","password":"StrongPass123!"}
                                """))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"No Phone B","email":"nophone-b@example.com","password":"StrongPass123!","phone":"   "}
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void signup_blankPhone_doesNotConflictWithRealPhone() throws Exception {
        // A blank phone must also not be mistaken for an already-registered real phone.
        mockMvc.perform(post("/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Has Phone","email":"hasphone@example.com","password":"StrongPass123!","phone":"01000000099"}
                                """))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"No Phone","email":"nophone-c@example.com","password":"StrongPass123!","phone":""}
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void login_validCredentials_returns200WithTokens() throws Exception {
        signup("login@example.com", "01000000002");
        mockMvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"login@example.com","password":"StrongPass123!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty());
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        mockMvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"nobody@example.com","password":"WrongPass123!"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_withValidToken_returnsNewTokenPair() throws Exception {
        String refreshToken = signupAndGetRefreshToken("refresh@example.com", "01000000003");
        mockMvc.perform(post("/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(refreshToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty());
    }

    @Test
    void refresh_withGarbageToken_returns401() throws Exception {
        mockMvc.perform(post("/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"not-a-real-token"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_withoutToken_returns401Envelope() throws Exception {
        mockMvc.perform(get("/v1/patients"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void protectedEndpoint_withGarbageToken_returns401Envelope() throws Exception {
        mockMvc.perform(get("/v1/patients")
                        .header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Autowired
    RestAccessDeniedHandler restAccessDeniedHandler;

    @Test
    void accessDeniedHandler_writes403Envelope() throws Exception {
        var request = new MockHttpServletRequest();
        request.setMethod("GET");
        request.setRequestURI("/v1/patients");
        var response = new MockHttpServletResponse();

        restAccessDeniedHandler.handle(request, response, new AccessDeniedException("denied"));

        assertThat(response.getStatus()).isEqualTo(403);
        JsonNode json = objectMapper.readTree(response.getContentAsString());
        assertThat(json.path("code").asInt()).isEqualTo(403);
        assertThat(json.path("message").asText()).isNotBlank();
    }

    private String signupAndGetRefreshToken(String email, String phone) throws Exception {
        MvcResult result = mockMvc.perform(post("/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Test Patient","email":"%s","password":"StrongPass123!","phone":"%s"}
                                """.formatted(email, phone)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("refreshToken").asText();
    }

    private void signup(String email, String phone) throws Exception {
        mockMvc.perform(post("/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Test Patient","email":"%s","password":"StrongPass123!","phone":"%s"}
                                """.formatted(email, phone)))
                .andExpect(status().isCreated());
    }
}
