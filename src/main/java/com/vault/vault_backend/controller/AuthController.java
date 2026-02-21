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
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentification", description = "Register, Login, Refresh, Logout")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Créer un compte")
    public ResponseEntity<LoginResponseDTO> register(
            @Valid @RequestBody UserRegisterDTO dto,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(authService.register(dto, request.getRemoteAddr()));
    }

    @PostMapping("/login")
    @Operation(summary = "Se connecter")
    public ResponseEntity<LoginResponseDTO> login(
            @Valid @RequestBody LoginRequestDTO dto,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(authService.login(dto, request.getRemoteAddr()));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rafraîchir le token")
    public ResponseEntity<LoginResponseDTO> refresh(
            @Valid @RequestBody RefreshTokenRequestDTO dto
    ) {
        return ResponseEntity.ok(authService.refresh(dto));
    }

    @PostMapping("/logout")
    @Operation(summary = "Se déconnecter")
    public ResponseEntity<String> logout(HttpServletRequest request) {
        authService.logout(
                request.getHeader("Authorization"),
                request.getRemoteAddr()
        );
        return ResponseEntity.ok("Déconnexion réussie");
    }
}