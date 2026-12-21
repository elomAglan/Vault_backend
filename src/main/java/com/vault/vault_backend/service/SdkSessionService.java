package com.vault.vault_backend.service;

import com.vault.vault_backend.exception.ApiException;
import com.vault.vault_backend.dto.SdkSessionResponseDTO;
import com.vault.vault_backend.model.Project;
import com.vault.vault_backend.model.SdkSession;
import com.vault.vault_backend.repository.ProjectRepository;
import com.vault.vault_backend.repository.SdkSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SdkSessionService {

    private final SdkSessionRepository sdkSessionRepository;
    private final ProjectRepository projectRepository;

    // ===================== LISTER =====================

    public Map<String, Object> getSessions(String secretKey, int page, int size) {
        Project project = getProjectBySecretKey(secretKey);

        Page<SdkSession> result = sdkSessionRepository
                .findAllByProjectIdOrderByCreatedAtDesc(
                        project.getId(), PageRequest.of(page, size)
                );

        Map<String, Object> response = new HashMap<>();
        response.put("sessions", result.getContent().stream().map(this::toDTO).toList());
        response.put("totalElements", result.getTotalElements());
        response.put("totalPages", result.getTotalPages());
        response.put("currentPage", page);
        return response;
    }

    // ===================== RÉVOQUER =====================

    @Transactional
    public void revokeSession(String secretKey, Long sessionId) {
        Project project = getProjectBySecretKey(secretKey);
        SdkSession session = sdkSessionRepository.findById(sessionId)
                .orElseThrow(() -> ApiException.notFound("Session introuvable"));

        if (!session.getProjectId().equals(project.getId())) {
            throw ApiException.forbidden("Accès refusé");
        }

        session.setActive(false);
        sdkSessionRepository.save(session);
    }

    // ===================== CRÉER (appelé au login) =====================

    public void createSession(Long projectId, String email, String ipAddress, String userAgent) {
        SdkSession session = SdkSession.builder()
                .email(email)
                .projectId(projectId)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .active(true)
                .build();
        sdkSessionRepository.save(session);
    }

    // ===================== UTILITAIRES =====================

    private Project getProjectBySecretKey(String secretKey) {
        return projectRepository.findBySecretKey(secretKey)
                .orElseThrow(() -> ApiException.unauthorized("Clé secrète invalide"));
    }

    private SdkSessionResponseDTO toDTO(SdkSession session) {
        return SdkSessionResponseDTO.builder()
                .id(session.getId())
                .email(session.getEmail())
                .ipAddress(session.getIpAddress())
                .userAgent(session.getUserAgent())
                .active(session.isActive())
                .createdAt(session.getCreatedAt())
                .build();
    }
}