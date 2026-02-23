package com.vault.vault_backend.service;

import com.vault.vault_backend.dto.WebhookConfigDTO;
import com.vault.vault_backend.dto.WebhookConfigResponseDTO;
import com.vault.vault_backend.model.*;
import com.vault.vault_backend.repository.ProjectRepository;
import com.vault.vault_backend.repository.WebhookConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookService {

    private final WebhookConfigRepository webhookConfigRepository;
    private final ProjectRepository projectRepository;
    private final RestTemplate restTemplate;

    // ===================== CRUD =====================

    @Transactional
    public WebhookConfigResponseDTO create(Long projectId, WebhookConfigDTO dto) {
        Project project = getProject(projectId);

        WebhookConfig webhook = WebhookConfig.builder()
                .url(dto.getUrl())
                .enabled(dto.isEnabled())
                .events(dto.getEvents())
                .project(project)
                .build();

        return mapToDTO(webhookConfigRepository.save(webhook));
    }

    public List<WebhookConfigResponseDTO> getAll(Long projectId) {
        getProject(projectId);
        return webhookConfigRepository.findAllByProjectId(projectId)
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Transactional
    public WebhookConfigResponseDTO update(Long projectId, Long webhookId, WebhookConfigDTO dto) {
        getProject(projectId);
        WebhookConfig webhook = webhookConfigRepository
                .findByIdAndProjectId(webhookId, projectId)
                .orElseThrow(() -> new RuntimeException("Webhook introuvable"));

        webhook.setUrl(dto.getUrl());
        webhook.setEvents(dto.getEvents());
        webhook.setEnabled(dto.isEnabled());

        return mapToDTO(webhookConfigRepository.save(webhook));
    }

    @Transactional
    public void delete(Long projectId, Long webhookId) {
        getProject(projectId);
        WebhookConfig webhook = webhookConfigRepository
                .findByIdAndProjectId(webhookId, projectId)
                .orElseThrow(() -> new RuntimeException("Webhook introuvable"));
        webhookConfigRepository.delete(webhook);
    }

    // ===================== ENVOI =====================

    @Async
    public void send(Long projectId, WebhookEvent event, Object data) {
        List<WebhookConfig> webhooks = webhookConfigRepository
                .findAllByProjectId(projectId)
                .stream()
                .filter(w -> w.isEnabled() && w.getEvents().contains(event))
                .toList();

        for (WebhookConfig webhook : webhooks) {
            try {
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.set("X-Vault-Secret", webhook.getSecret());
                headers.set("X-Vault-Event", event.name());

                Map<String, Object> payload = Map.of(
                        "event", event.name(),
                        "timestamp", LocalDateTime.now().toString(),
                        "data", data
                );

                HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);
                restTemplate.postForEntity(webhook.getUrl(), request, String.class);

                log.info("Webhook envoyé : {} -> {}", event, webhook.getUrl());
            } catch (Exception e) {
                log.error("Échec webhook {} -> {} : {}", event, webhook.getUrl(), e.getMessage());
            }
        }
    }

    // ===================== UTILITAIRES =====================

    private Project getProject(Long projectId) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Projet introuvable"));
        if (!project.getUser().getEmail().equals(email)) {
            throw new RuntimeException("Accès refusé");
        }
        return project;
    }

    private WebhookConfigResponseDTO mapToDTO(WebhookConfig webhook) {
        return WebhookConfigResponseDTO.builder()
                .id(webhook.getId())
                .url(webhook.getUrl())
                .secret(webhook.getSecret())
                .enabled(webhook.isEnabled())
                .events(webhook.getEvents())
                .createdAt(webhook.getCreatedAt())
                .build();
    }
}