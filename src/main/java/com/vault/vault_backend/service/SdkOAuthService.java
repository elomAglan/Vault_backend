package com.vault.vault_backend.service;

import com.vault.vault_backend.model.AuthProvider;
import com.vault.vault_backend.model.Project;
import com.vault.vault_backend.model.ProjectUser;
import com.vault.vault_backend.model.WebhookEvent;
import com.vault.vault_backend.repository.ProjectRepository;
import com.vault.vault_backend.repository.ProjectUserRepository;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SdkOAuthService {

    private final ProjectRepository projectRepository;
    private final ProjectUserRepository projectUserRepository;
    private final SdkSessionService sdkSessionService;
    private final WebhookService webhookService;
    private final RestTemplate restTemplate;

    @Value("${sdk.oauth.google.client-id}") private String googleClientId;
    @Value("${sdk.oauth.google.client-secret}") private String googleClientSecret;
    @Value("${sdk.oauth.github.client-id}") private String githubClientId;
    @Value("${sdk.oauth.github.client-secret}") private String githubClientSecret;
    @Value("${app.backend.url:http://localhost:8080}") private String backendUrl;

    // ===================== GOOGLE =====================
    public String buildGoogleAuthUrl(String publicKey) {
        Project project = validateProject(publicKey);
        checkAuthProvider(project, AuthProvider.GOOGLE);

        String callbackUrl = backendUrl + "/sdk/oauth/google/callback";
        return "https://accounts.google.com/o/oauth2/v2/auth" +
                "?client_id=" + googleClientId +
                "&redirect_uri=" + encode(callbackUrl) +
                "&response_type=code" +
                "&scope=" + encode("email profile") +
                "&state=" + publicKey;
    }

    public void handleGoogleCallback(String publicKey, String code, HttpServletResponse response) throws IOException {
        Project project = validateProject(publicKey);
        checkAuthProvider(project, AuthProvider.GOOGLE);

        try {
            Map<String, Object> tokenResponse = exchangeGoogleCode(code, backendUrl + "/sdk/oauth/google/callback");
            String accessToken = (String) tokenResponse.get("access_token");

            Map<String, Object> userInfo = getGoogleUserInfo(accessToken);
            String email = (String) userInfo.get("email");
            String firstName = (String) userInfo.get("given_name");
            String lastName = (String) userInfo.getOrDefault("family_name", "");

            String sessionToken = processOAuthUser(project, email, firstName, lastName);

            // webhook USER_CREATED si nouvel utilisateur
            webhookService.send(project.getId(), WebhookEvent.USER_CREATED, Map.of(
                    "email", email,
                    "firstName", firstName,
                    "lastName", lastName
            ));

            String redirectUrl = buildRedirectUrl(project, sessionToken, email, firstName, lastName);
            response.sendRedirect(redirectUrl);

        } catch (Exception e) {
            log.error("Erreur Google OAuth : {}", e.getMessage());
            response.sendRedirect(getRedirectUrl(project) + "/auth/callback?error=oauth_failed");
        }
    }

    // ===================== GITHUB =====================
    public String buildGithubAuthUrl(String publicKey) {
        Project project = validateProject(publicKey);
        checkAuthProvider(project, AuthProvider.GITHUB);

        String callbackUrl = backendUrl + "/sdk/oauth/github/callback";
        return "https://github.com/login/oauth/authorize" +
                "?client_id=" + githubClientId +
                "&redirect_uri=" + encode(callbackUrl) +
                "&scope=user:email" +
                "&state=" + publicKey;
    }

    public void handleGithubCallback(String publicKey, String code, HttpServletResponse response) throws IOException {
        Project project = validateProject(publicKey);
        checkAuthProvider(project, AuthProvider.GITHUB);

        try {
            String accessToken = exchangeGithubCode(code, backendUrl + "/sdk/oauth/github/callback");

            Map<String, Object> userInfo = getGithubUserInfo(accessToken);
            String email = getGithubEmail(accessToken, userInfo);
            String name = (String) userInfo.getOrDefault("name", userInfo.get("login"));
            String firstName = name.contains(" ") ? name.split(" ")[0] : name;
            String lastName = name.contains(" ") ? name.split(" ", 2)[1] : "";

            String sessionToken = processOAuthUser(project, email, firstName, lastName);

            // webhook USER_CREATED si nouvel utilisateur
            webhookService.send(project.getId(), WebhookEvent.USER_CREATED, Map.of(
                    "email", email,
                    "firstName", firstName,
                    "lastName", lastName
            ));

            String redirectUrl = buildRedirectUrl(project, sessionToken, email, firstName, lastName);
            response.sendRedirect(redirectUrl);

        } catch (Exception e) {
            log.error("Erreur GitHub OAuth : {}", e.getMessage());
            response.sendRedirect(getRedirectUrl(project) + "/auth/oauth/callback?error=oauth_failed");
        }
    }

    // ===================== UTILITAIRES =====================
    private void checkAuthProvider(Project project, AuthProvider provider) {
        if (project.getAuthProviders() == null ||
                project.getAuthProviders().stream().noneMatch(p -> p.name().equals(provider.name()))) {
            throw new RuntimeException(provider + " OAuth n'est pas activé pour ce projet");
        }
    }

    private String processOAuthUser(Project project, String email, String firstName, String lastName) {
        ProjectUser user = projectUserRepository
                .findByEmailAndProjectId(email, project.getId())
                .orElseGet(() -> {
                    ProjectUser newUser = ProjectUser.builder()
                            .email(email)
                            .firstName(firstName)
                            .lastName(lastName)
                            .password(UUID.randomUUID().toString())
                            .project(project)
                            .enabled(true)
                            .build();
                    return projectUserRepository.save(newUser);
                });

        String sessionToken = UUID.randomUUID().toString();
        sdkSessionService.createSession(project.getId(), email, null, null);
        return sessionToken;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> exchangeGoogleCode(String code, String redirectUri) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("code", code);
        params.add("client_id", googleClientId);
        params.add("client_secret", googleClientSecret);
        params.add("redirect_uri", redirectUri);
        params.add("grant_type", "authorization_code");

        ResponseEntity<Map> response = restTemplate.postForEntity(
                "https://oauth2.googleapis.com/token",
                new HttpEntity<>(params, headers),
                Map.class
        );
        return response.getBody();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getGoogleUserInfo(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        ResponseEntity<Map> response = restTemplate.exchange(
                "https://www.googleapis.com/oauth2/v3/userinfo",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                Map.class
        );
        return response.getBody();
    }

    private String exchangeGithubCode(String code, String redirectUri) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.set("Accept", "application/json");

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("code", code);
        params.add("client_id", githubClientId);
        params.add("client_secret", githubClientSecret);
        params.add("redirect_uri", redirectUri);

        ResponseEntity<Map> response = restTemplate.postForEntity(
                "https://github.com/login/oauth/access_token",
                new HttpEntity<>(params, headers),
                Map.class
        );
        return (String) response.getBody().get("access_token");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getGithubUserInfo(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.set("Accept", "application/json");
        ResponseEntity<Map> response = restTemplate.exchange(
                "https://api.github.com/user",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                Map.class
        );
        return response.getBody();
    }

    @SuppressWarnings("unchecked")
    private String getGithubEmail(String accessToken, Map<String, Object> userInfo) {
        if (userInfo.get("email") != null) return (String) userInfo.get("email");

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.set("Accept", "application/json");

        ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                "https://api.github.com/user/emails",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                new org.springframework.core.ParameterizedTypeReference<List<Map<String, Object>>>() {}
        );

        List<Map<String, Object>> emails = response.getBody();
        if (emails == null) throw new RuntimeException("Email GitHub introuvable");

        return emails.stream()
                .filter(e -> Boolean.TRUE.equals(e.get("primary")))
                .map(e -> (String) e.get("email"))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Email GitHub introuvable"));
    }

    private String buildRedirectUrl(Project project, String token, String email, String firstName, String lastName) {
        String base = getRedirectUrl(project);
        return String.format("%s/auth/oauth/callback?token=%s&email=%s&firstName=%s&lastName=%s",
                base,
                encode(token),
                encode(email),
                encode(firstName),
                encode(lastName)
        );
    }

    private String getRedirectUrl(Project project) {
        return project.getRedirectUrl() != null ? project.getRedirectUrl() : "http://localhost:3000";
    }

    private Project validateProject(String publicKey) {
        return projectRepository.findByPublicKey(publicKey)
                .orElseThrow(() -> new RuntimeException("Clé publique invalide"));
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}