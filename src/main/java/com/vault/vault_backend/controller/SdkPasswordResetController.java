package com.vault.vault_backend.controller;

import com.vault.vault_backend.dto.SdkForgotPasswordDTO;
import com.vault.vault_backend.dto.SdkResetPasswordDTO;
import com.vault.vault_backend.service.SdkPasswordResetService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/sdk/{publicKey}/auth")
@RequiredArgsConstructor
@Tag(name = "SDK Password Reset")
public class SdkPasswordResetController {

    private final SdkPasswordResetService sdkPasswordResetService;

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(
            @PathVariable String publicKey,
            @Valid @RequestBody SdkForgotPasswordDTO dto
    ) {
        sdkPasswordResetService.forgotPassword(publicKey, dto.getEmail());
        return ResponseEntity.ok(Map.of(
                "message", "Si cet email existe, un lien a été envoyé"
        ));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(
            @PathVariable String publicKey,
            @Valid @RequestBody SdkResetPasswordDTO dto
    ) {
        sdkPasswordResetService.resetPassword(publicKey, dto.getToken(), dto.getNewPassword());
        return ResponseEntity.ok(Map.of("message", "Mot de passe réinitialisé"));
    }
}