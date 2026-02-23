package com.vault.vault_backend.controller;

import com.vault.vault_backend.service.SdkSessionService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/sdk/admin/sessions")
@RequiredArgsConstructor
@Tag(name = "SDK Sessions")
public class SdkSessionController {

    private final SdkSessionService sdkSessionService;

    @GetMapping
    public ResponseEntity<?> getSessions(
            @RequestHeader("X-Secret-Key") String secretKey,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(sdkSessionService.getSessions(secretKey, page, size));
    }

    @DeleteMapping("/{sessionId}")
    public ResponseEntity<?> revokeSession(
            @RequestHeader("X-Secret-Key") String secretKey,
            @PathVariable Long sessionId
    ) {
        sdkSessionService.revokeSession(secretKey, sessionId);
        return ResponseEntity.ok(Map.of("message", "Session révoquée"));
    }
}