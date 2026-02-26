package com.vault.vault_backend.controller;

import com.vault.vault_backend.dto.LoginRequestDTO;
import com.vault.vault_backend.dto.LoginResponseDTO;
import com.vault.vault_backend.dto.RefreshTokenRequestDTO;
import com.vault.vault_backend.dto.UserRegisterDTO;
import com.vault.vault_backend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentification", description = "Register, Login, Refresh, Logout")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Créer un compte")
    public ResponseEntity<?> register(
            @Valid @RequestBody UserRegisterDTO dto,
            HttpServletRequest request
    ) {
        try {
            LoginResponseDTO response = authService.register(dto, request.getRemoteAddr());
            return ResponseEntity.ok(response);
        } catch (ResponseStatusException ex) {
            return ResponseEntity.status(ex.getStatusCode())
                    .body(Map.of("message", ex.getReason()));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Erreur serveur lors de l'inscription"));
        }
    }

    @PostMapping("/login")
    @Operation(summary = "Se connecter")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequestDTO dto,
            HttpServletRequest request
    ) {
        try {
            LoginResponseDTO response = authService.login(dto, request.getRemoteAddr());
            return ResponseEntity.ok(response);
        } catch (ResponseStatusException ex) {
            return ResponseEntity.status(ex.getStatusCode())
                    .body(Map.of("message", ex.getReason()));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Erreur serveur lors de la connexion"));
        }
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rafraîchir le token")
    public ResponseEntity<?> refresh(@Valid @RequestBody RefreshTokenRequestDTO dto) {
        try {
            LoginResponseDTO response = authService.refresh(dto);
            return ResponseEntity.ok(response);
        } catch (ResponseStatusException ex) {
            return ResponseEntity.status(ex.getStatusCode())
                    .body(Map.of("message", ex.getReason()));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Erreur serveur lors du rafraîchissement du token"));
        }
    }

    @PostMapping("/logout")
    @Operation(summary = "Se déconnecter")
    public ResponseEntity<?> logout(HttpServletRequest request) {
        try {
            authService.logout(
                    request.getHeader("Authorization"),
                    request.getRemoteAddr()
            );
            return ResponseEntity.ok(Map.of("message", "Déconnexion réussie"));
        } catch (ResponseStatusException ex) {
            return ResponseEntity.status(ex.getStatusCode())
                    .body(Map.of("message", ex.getReason()));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Erreur serveur lors de la déconnexion"));
        }
    }
}