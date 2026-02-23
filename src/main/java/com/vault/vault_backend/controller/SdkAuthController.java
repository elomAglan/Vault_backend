package com.vault.vault_backend.controller;

import com.vault.vault_backend.dto.SdkAuthResponseDTO;
import com.vault.vault_backend.dto.SdkLoginDTO;
import com.vault.vault_backend.dto.SdkRegisterDTO;
import com.vault.vault_backend.service.SdkAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/sdk/{publicKey}/auth")
@RequiredArgsConstructor
@Tag(name = "SDK Auth", description = "Routes appelées par le SDK @securevault/js")
public class SdkAuthController {

    private final SdkAuthService sdkAuthService;

    @PostMapping("/register")
    @Operation(summary = "Inscription via SDK")
    public ResponseEntity<SdkAuthResponseDTO> register(
            @PathVariable String publicKey,
            @Valid @RequestBody SdkRegisterDTO dto
    ) {
        return ResponseEntity.ok(sdkAuthService.register(publicKey, dto));
    }

    @PostMapping("/login")
    @Operation(summary = "Connexion via SDK")
    public ResponseEntity<SdkAuthResponseDTO> login(
            @PathVariable String publicKey,
            @Valid @RequestBody SdkLoginDTO dto,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(sdkAuthService.login(publicKey, dto, request));
    }
}