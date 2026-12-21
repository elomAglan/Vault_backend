package com.vault.vault_backend.service;

import com.vault.vault_backend.exception.ApiException;
import com.vault.vault_backend.dto.SdkAdminUserDTO;
import com.vault.vault_backend.model.Project;
import com.vault.vault_backend.model.ProjectUser;
import com.vault.vault_backend.model.WebhookEvent;
import com.vault.vault_backend.repository.ProjectRepository;
import com.vault.vault_backend.repository.ProjectUserRepository;
import com.vault.vault_backend.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SdkAdminService {

    private final ProjectRepository projectRepository;
    private final ProjectUserRepository projectUserRepository;
    private final JwtUtil jwtUtil;
    private final WebhookService webhookService;

    // ===================== LISTER =====================

    public List<SdkAdminUserDTO> getUsers(String secretKey) {
        Project project = getProjectBySecretKey(secretKey);
        return projectUserRepository.findAllByProjectId(project.getId())
                .stream()
                .map(this::toDTO)
                .toList();
    }

    // ===================== SUPPRIMER =====================

    @Transactional
    public void deleteUser(String secretKey, String email) {
        Project project = getProjectBySecretKey(secretKey);
        ProjectUser user = projectUserRepository
                .findByEmailAndProjectId(email, project.getId())
                .orElseThrow(() -> ApiException.notFound("Utilisateur introuvable"));
        projectUserRepository.delete(user);

        webhookService.send(project.getId(), WebhookEvent.USER_DELETED, Map.of(
                "email", email
        ));
    }

    // ===================== DÉSACTIVER =====================

    @Transactional
    public void disableUser(String secretKey, String email) {
        Project project = getProjectBySecretKey(secretKey);
        ProjectUser user = projectUserRepository
                .findByEmailAndProjectId(email, project.getId())
                .orElseThrow(() -> ApiException.notFound("Utilisateur introuvable"));
        user.setEnabled(false);
        projectUserRepository.save(user);

        webhookService.send(project.getId(), WebhookEvent.USER_DISABLED, Map.of(
                "email", email
        ));
    }

    // ===================== ACTIVER =====================

    @Transactional
    public void enableUser(String secretKey, String email) {
        Project project = getProjectBySecretKey(secretKey);
        ProjectUser user = projectUserRepository
                .findByEmailAndProjectId(email, project.getId())
                .orElseThrow(() -> ApiException.notFound("Utilisateur introuvable"));
        user.setEnabled(true);
        projectUserRepository.save(user);

        webhookService.send(project.getId(), WebhookEvent.USER_ENABLED, Map.of(
                "email", email
        ));
    }

    // ===================== VÉRIFIER TOKEN =====================

    /**
     * Vérifie un jeton présenté par un utilisateur final à l'application cliente.
     * Valide uniquement s'il s'agit d'un jeton d'accès SDK émis pour CE projet,
     * non expiré, et dont l'utilisateur existe toujours et n'est pas désactivé.
     */
    public Map<String, Object> verifyToken(String secretKey, String token) {
        Project project = getProjectBySecretKey(secretKey);
        if (token == null || token.isBlank()) {
            throw ApiException.badRequest("Le champ token est obligatoire");
        }

        Claims claims;
        try {
            claims = jwtUtil.extractAllClaims(token);
        } catch (ExpiredJwtException e) {
            return Map.of("valid", false, "expired", true, "error", "Token expiré");
        } catch (JwtException | IllegalArgumentException e) {
            return Map.of("valid", false, "error", "Token invalide");
        }

        Long tokenProjectId = claims.get(JwtUtil.CLAIM_PROJECT_ID, Long.class);
        boolean sameProject = JwtUtil.TYPE_SDK_ACCESS.equals(claims.get(JwtUtil.CLAIM_TYPE, String.class))
                && project.getId().equals(tokenProjectId);
        if (!sameProject) {
            return Map.of("valid", false, "error", "Token invalide pour ce projet");
        }

        String email = claims.getSubject();
        boolean active = projectUserRepository.findByEmailAndProjectId(email, project.getId())
                .map(ProjectUser::isEnabled)
                .orElse(false);
        if (!active) {
            return Map.of("valid", false, "error", "Utilisateur désactivé ou supprimé");
        }

        return Map.of("valid", true, "email", email, "expired", false);
    }

    // ===================== UTILITAIRES =====================

    private Project getProjectBySecretKey(String secretKey) {
        return projectRepository.findBySecretKey(secretKey)
                .orElseThrow(() -> ApiException.unauthorized("Clé secrète invalide"));
    }

    private SdkAdminUserDTO toDTO(ProjectUser user) {
        return SdkAdminUserDTO.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .enabled(user.isEnabled())
                .createdAt(user.getCreatedAt())
                .build();
    }

    public Map<String, Object> searchUsers(String secretKey, String query, int page, int size) {
        Project project = getProjectBySecretKey(secretKey);

        Page<ProjectUser> result = projectUserRepository.searchByProjectId(
                project.getId(), query, PageRequest.of(page, size)
        );

        Map<String, Object> response = new HashMap<>();
        response.put("users", result.getContent().stream().map(this::toDTO).toList());
        response.put("totalElements", result.getTotalElements());
        response.put("totalPages", result.getTotalPages());
        response.put("currentPage", page);
        return response;
    }
}