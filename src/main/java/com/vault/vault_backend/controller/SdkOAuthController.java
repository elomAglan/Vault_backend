package com.vault.vault_backend.controller;

import com.vault.vault_backend.service.SdkOAuthService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequiredArgsConstructor
@Slf4j
@Tag(name = "SDK OAuth")
public class SdkOAuthController {

    private final SdkOAuthService sdkOAuthService;

    // ===== GOOGLE =====

    @GetMapping("/sdk/{publicKey}/oauth/google")
    public void redirectToGoogle(
            @PathVariable String publicKey,
            HttpServletResponse response
    ) throws IOException {
        try {
            String url = sdkOAuthService.buildGoogleAuthUrl(publicKey);
            response.sendRedirect(url);
        } catch (Exception e) {
            log.error("Erreur Google OAuth : {}", e.getMessage());
            response.sendError(403, e.getMessage());
        }
    }

    @GetMapping("/sdk/{publicKey}/oauth/google/callback")
    public void handleGoogleCallback(
            @PathVariable String publicKey,
            @RequestParam String code,
            HttpServletResponse response
    ) throws IOException {
        sdkOAuthService.handleGoogleCallback(publicKey, code, response);
    }

    // ===== GITHUB =====

    @GetMapping("/sdk/{publicKey}/oauth/github")
    public void redirectToGithub(
            @PathVariable String publicKey,
            HttpServletResponse response
    ) throws IOException {
        try {
            String url = sdkOAuthService.buildGithubAuthUrl(publicKey);
            response.sendRedirect(url);
        } catch (Exception e) {
            log.error("Erreur GitHub OAuth : {}", e.getMessage());
            response.sendError(403, e.getMessage());
        }
    }

    @GetMapping("/sdk/{publicKey}/oauth/github/callback")
    public void handleGithubCallback(
            @PathVariable String publicKey,
            @RequestParam String code,
            HttpServletResponse response
    ) throws IOException {
        sdkOAuthService.handleGithubCallback(publicKey, code, response);
    }

    // ===== CALLBACKS GÉNÉRIQUES (state = publicKey) =====

    @GetMapping("/sdk/oauth/google/callback")
    public void handleGoogleCallbackGeneric(
            @RequestParam String code,
            @RequestParam String state,
            HttpServletResponse response
    ) throws IOException {
        sdkOAuthService.handleGoogleCallback(state, code, response);
    }

    @GetMapping("/sdk/oauth/github/callback")
    public void handleGithubCallbackGeneric(
            @RequestParam String code,
            @RequestParam String state,
            HttpServletResponse response
    ) throws IOException {
        sdkOAuthService.handleGithubCallback(state, code, response);
    }
}