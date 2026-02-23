package com.vault.vault_backend.controller;

import com.vault.vault_backend.dto.WebhookConfigDTO;
import com.vault.vault_backend.dto.WebhookConfigResponseDTO;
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

    @PostMapping
    public ResponseEntity<WebhookConfigResponseDTO> create(
            @PathVariable Long projectId,
            @Valid @RequestBody WebhookConfigDTO dto
    ) {
        return ResponseEntity.ok(webhookService.create(projectId, dto));
    }

    @GetMapping
    public ResponseEntity<List<WebhookConfigResponseDTO>> getAll(
            @PathVariable Long projectId
    ) {
        return ResponseEntity.ok(webhookService.getAll(projectId));
    }

    @PutMapping("/{webhookId}")
    public ResponseEntity<WebhookConfigResponseDTO> update(
            @PathVariable Long projectId,
            @PathVariable Long webhookId,
            @Valid @RequestBody WebhookConfigDTO dto
    ) {
        return ResponseEntity.ok(webhookService.update(projectId, webhookId, dto));
    }

    @DeleteMapping("/{webhookId}")
    public ResponseEntity<?> delete(
            @PathVariable Long projectId,
            @PathVariable Long webhookId
    ) {
        webhookService.delete(projectId, webhookId);
        return ResponseEntity.ok(Map.of("message", "Webhook supprimé"));
    }
}