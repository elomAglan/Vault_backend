package com.vault.vault_backend.config;

import com.vault.vault_backend.service.OAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class OAuthSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final OAuthService oAuthService;
    @Value("${app.frontend.url}")
    private String frontendUrl;

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();

        // Détermine le provider depuis l'URL
        String requestURI = request.getRequestURI();
        String provider = requestURI.contains("github") ? "github" : "google";

        try {
            Map<String, String> tokens = oAuthService.processOAuthUser(oAuth2User, provider);

            // Redirige vers le frontend avec les tokens (valeurs encodées : un prénom
            // contenant un espace ou un "&" ne doit pas casser l'URL)
            String redirectUrl = String.format(
                    "%s/auth/oauth/callback?accessToken=%s&refreshToken=%s&email=%s&firstName=%s&lastName=%s",
                    frontendUrl,
                    encode(tokens.get("accessToken")),
                    encode(tokens.get("refreshToken")),
                    encode(tokens.get("email")),
                    encode(tokens.get("firstName")),
                    encode(tokens.get("lastName"))
            );

            response.sendRedirect(redirectUrl);
        } catch (Exception e) {
            log.error("Erreur OAuth : {}", e.getMessage());
            response.sendRedirect(frontendUrl + "/auth/login?error=oauth_failed");
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }
}