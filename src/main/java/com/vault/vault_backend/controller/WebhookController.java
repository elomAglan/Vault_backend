package com.vault.vault_backend.controller;

import com.vault.vault_backend.dto.WebhookConfigDTO;
import com.vault.vault_backend.dto.WebhookConfigResponseDTO;
import com.vault.vault_backend.service.ProjectAccessService;
import com.vault.vault_backend.service.WebhookService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects/{projectId}/webhooks")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Webhooks")
public class WebhookController {

    private final WebhookService webhookService;
    private final ProjectAccessService projectAccessService;

    @GetMapping
    public ResponseEntity<List<WebhookConfigResponseDTO>> getAll(
            @PathVariable Long projectId
    ) {
        if (!projectAccessService.hasAccess(projectId)) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(webhookService.getAll(projectId));
    }

    @PostMapping
    public ResponseEntity<?> create(
            @PathVariable Long projectId,
            @Valid @RequestBody WebhookConfigDTO dto
    ) {
        if (!projectAccessService.isAdminOrOwner(projectId)) {
            return ResponseEntity.status(403).body(Map.of("message", "Accès refusé — rôle insuffisant"));
        }
        return ResponseEntity.ok(webhookService.create(projectId, dto));
    }

    @PutMapping("/{webhookId}")
    public ResponseEntity<?> update(
            @PathVariable Long projectId,
            @PathVariable Long webhookId,
            @Valid @RequestBody WebhookConfigDTO dto
    ) {
        if (!projectAccessService.isAdminOrOwner(projectId)) {
            return ResponseEntity.status(403).body(Map.of("message", "Accès refusé — rôle insuffisant"));
        }
        return ResponseEntity.ok(webhookService.update(projectId, webhookId, dto));
    }

    @DeleteMapping("/{webhookId}")
    public ResponseEntity<?> delete(
            @PathVariable Long projectId,
            @PathVariable Long webhookId
    ) {
        if (!projectAccessService.isAdminOrOwner(projectId)) {
            return ResponseEntity.status(403).body(Map.of("message", "Accès refusé — rôle insuffisant"));
        }
        webhookService.delete(projectId, webhookId);
        return ResponseEntity.ok(Map.of("message", "Webhook supprimé"));
    }
}