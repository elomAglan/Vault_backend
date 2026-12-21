package com.vault.vault_backend.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vault.vault_backend.service.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de bout en bout (H2 + MockMvc) des règles d'authentification et d'isolation entre projets.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIntegrationTest {

    private static final String PASSWORD = "Password123!";

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @MockitoBean
    EmailService emailService;

    // ===================== HELPERS =====================

    private ResultActions post(String url, String bearer, Object body) throws Exception {
        var req = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body));
        if (bearer != null) req.header("Authorization", "Bearer " + bearer);
        return mvc.perform(req);
    }

    private JsonNode read(ResultActions actions) throws Exception {
        return json.readTree(actions.andReturn().getResponse().getContentAsString());
    }

    private static String uniqueEmail() {
        return "dev-" + UUID.randomUUID() + "@example.com";
    }

    /** Crée un compte dashboard et renvoie la réponse (accessToken, refreshToken…). */
    private JsonNode registerDev() throws Exception {
        return read(post("/api/auth/register", null, Map.of(
                "firstName", "Ada", "lastName", "Lovelace",
                "email", uniqueEmail(), "password", PASSWORD))
                .andExpect(status().isOk()));
    }

    private JsonNode createProject(String accessToken) throws Exception {
        return read(post("/api/projects", accessToken, Map.of(
                "name", "Projet " + UUID.randomUUID().toString().substring(0, 8),
                "authProviders", List.of("PASSWORD"),
                "theme", "LIGHT",
                "primaryColor", "#2563EB"))
                .andExpect(status().isOk()));
    }

    private String sdkRegister(String publicKey) throws Exception {
        return read(post("/sdk/" + publicKey + "/auth/register", null, Map.of(
                "firstName", "End", "lastName", "User",
                "email", uniqueEmail(), "password", PASSWORD))
                .andExpect(status().isOk()))
                .get("accessToken").asText();
    }

    private ResultActions verifySdkToken(String secretKey, String token) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/sdk/admin/verify-token")
                .header("X-Secret-Key", secretKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("token", token))));
    }

    // ===================== ENDPOINTS PUBLICS =====================

    @Test
    void healthEndpointIsPublic() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("UP")));
    }

    @Test
    void openApiDocumentationIsPublic() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title", is("SecureVault API")));
    }

    @Test
    void otherActuatorEndpointsAreNotExposed() throws Exception {
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
    }

    // ===================== AUTH DASHBOARD =====================

    @Test
    void accessTokenAuthenticatesRequests() throws Exception {
        String access = registerDev().get("accessToken").asText();

        mvc.perform(get("/api/profile").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk());
    }

    @Test
    void refreshTokenCannotBeUsedAsAccessToken() throws Exception {
        String refresh = registerDev().get("refreshToken").asText();

        mvc.perform(get("/api/profile").header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithoutTokenReturns401() throws Exception {
        mvc.perform(get("/api/profile")).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshRotatesTokensAndRevokesPreviousOnes() throws Exception {
        JsonNode first = registerDev();
        String oldAccess = first.get("accessToken").asText();

        JsonNode refreshed = read(post("/api/auth/refresh", null,
                Map.of("refreshToken", first.get("refreshToken").asText()))
                .andExpect(status().isOk()));

        mvc.perform(get("/api/profile").header("Authorization", "Bearer " + oldAccess))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/profile").header("Authorization", "Bearer " + refreshed.get("accessToken").asText()))
                .andExpect(status().isOk());
    }

    @Test
    void logoutRevokesAccessToken() throws Exception {
        String access = registerDev().get("accessToken").asText();

        post("/api/auth/logout", access, Map.of()).andExpect(status().isOk());

        mvc.perform(get("/api/profile").header("Authorization", "Bearer " + access))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        registerDev();
        post("/api/auth/login", null, Map.of("email", "nobody@example.com", "password", "bad-password"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));
    }

    @Test
    void invalidPayloadReturns400WithFieldErrors() throws Exception {
        post("/api/auth/register", null, Map.of("email", "not-an-email", "password", "short"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        String email = uniqueEmail();
        Map<String, String> body = Map.of("firstName", "A", "lastName", "B", "email", email, "password", PASSWORD);
        post("/api/auth/register", null, body).andExpect(status().isOk());

        post("/api/auth/register", null, body)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));
    }

    // ===================== SDK : ISOLATION ENTRE PROJETS =====================

    @Test
    void sdkTokenIsValidOnlyForItsOwnProject() throws Exception {
        String dev = registerDev().get("accessToken").asText();
        JsonNode projectA = createProject(dev);
        JsonNode projectB = createProject(dev);

        String tokenA = sdkRegister(projectA.get("publicKey").asText());

        verifySdkToken(projectA.get("secretKey").asText(), tokenA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid", is(true)));

        verifySdkToken(projectB.get("secretKey").asText(), tokenA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid", is(false)));
    }

    @Test
    void dashboardTokenIsNotAValidSdkToken() throws Exception {
        String dev = registerDev().get("accessToken").asText();
        JsonNode project = createProject(dev);

        verifySdkToken(project.get("secretKey").asText(), dev)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid", is(false)));
    }

    @Test
    void wrongSecretKeyIsRejected() throws Exception {
        verifySdkToken("not-a-secret-key", "whatever")
                .andExpect(status().isUnauthorized());
    }

    // ===================== ÉQUIPE =====================

    @Test
    void cannotCancelInvitationOfAnotherProject() throws Exception {
        String dev = registerDev().get("accessToken").asText();
        long projectA = createProject(dev).get("id").asLong();
        long projectB = createProject(dev).get("id").asLong();

        long invitationId = read(post("/api/projects/" + projectA + "/team/invite", dev,
                Map.of("email", uniqueEmail()))
                .andExpect(status().isOk()))
                .get("id").asLong();

        mvc.perform(delete("/api/projects/" + projectB + "/team/invitations/" + invitationId)
                        .header("Authorization", "Bearer " + dev))
                .andExpect(status().isNotFound());

        mvc.perform(delete("/api/projects/" + projectA + "/team/invitations/" + invitationId)
                        .header("Authorization", "Bearer " + dev))
                .andExpect(status().isOk());
    }

    @Test
    void otherDeveloperCannotReadProjectTeam() throws Exception {
        String owner = registerDev().get("accessToken").asText();
        String stranger = registerDev().get("accessToken").asText();
        long project = createProject(owner).get("id").asLong();

        mvc.perform(get("/api/projects/" + project + "/team/members")
                        .header("Authorization", "Bearer " + stranger))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidRoleIsRejectedWith400() throws Exception {
        String dev = registerDev().get("accessToken").asText();
        long project = createProject(dev).get("id").asLong();

        mvc.perform(patch("/api/projects/" + project + "/team/members/999/role")
                        .header("Authorization", "Bearer " + dev)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("role", "OWNER"))))
                .andExpect(status().isBadRequest());
    }

    // ===================== WEBHOOKS =====================

    @Test
    void webhookToInternalAddressIsRejected() throws Exception {
        String dev = registerDev().get("accessToken").asText();
        long project = createProject(dev).get("id").asLong();

        post("/api/projects/" + project + "/webhooks", dev, Map.of(
                "url", "http://169.254.169.254/latest/meta-data",
                "events", List.of("USER_CREATED")))
                .andExpect(status().isBadRequest());
    }
}
