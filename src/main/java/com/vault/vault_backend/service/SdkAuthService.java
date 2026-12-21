package com.vault.vault_backend.service;

import com.vault.vault_backend.exception.ApiException;
import com.vault.vault_backend.dto.SdkAuthResponseDTO;
import com.vault.vault_backend.dto.SdkLoginDTO;
import com.vault.vault_backend.dto.SdkRegisterDTO;
import com.vault.vault_backend.model.Project;
import com.vault.vault_backend.model.ProjectUser;
import com.vault.vault_backend.model.WebhookEvent;
import com.vault.vault_backend.repository.ProjectRepository;
import com.vault.vault_backend.repository.ProjectUserRepository;
import com.vault.vault_backend.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class SdkAuthService {

    private final ProjectRepository projectRepository;
    private final ProjectUserRepository projectUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final WebhookService webhookService;
    private final SdkSessionService sdkSessionService;

    // ===================== REGISTER =====================

    @Transactional
    public SdkAuthResponseDTO register(String publicKey, SdkRegisterDTO dto) {
        Project project = getProjectByPublicKey(publicKey);

        if (projectUserRepository.existsByEmailAndProjectId(dto.getEmail(), project.getId())) {
            throw ApiException.conflict("Email déjà utilisé dans ce projet");
        }

        ProjectUser user = ProjectUser.builder()
                .firstName(dto.getFirstName())
                .lastName(dto.getLastName())
                .email(dto.getEmail())
                .password(passwordEncoder.encode(dto.getPassword()))
                .enabled(true)
                .project(project)
                .build();

        projectUserRepository.save(user);

        webhookService.send(project.getId(), WebhookEvent.USER_CREATED, Map.of(
                "email", user.getEmail(),
                "firstName", user.getFirstName(),
                "lastName", user.getLastName()
        ));

        return buildResponse(user, project);
    }

    // ===================== LOGIN =====================

    @Transactional
    public SdkAuthResponseDTO login(String publicKey, SdkLoginDTO dto, HttpServletRequest request) {
        Project project = getProjectByPublicKey(publicKey);

        ProjectUser user = projectUserRepository
                .findByEmailAndProjectId(dto.getEmail(), project.getId())
                .orElseThrow(() -> new BadCredentialsException("Email ou mot de passe incorrect"));

        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("Email ou mot de passe incorrect");
        }

        if (!user.isEnabled()) {
            throw ApiException.forbidden("Compte désactivé");
        }

        webhookService.send(project.getId(), WebhookEvent.USER_LOGIN, Map.of(
                "email", user.getEmail()
        ));

        sdkSessionService.createSession(
                project.getId(),
                user.getEmail(),
                request.getRemoteAddr(),
                request.getHeader("User-Agent")
        );

        return buildResponse(user, project);
    }

    // ===================== UTILITAIRES =====================

    private Project getProjectByPublicKey(String publicKey) {
        return projectRepository.findByPublicKey(publicKey)
                .orElseThrow(() -> ApiException.notFound("Clé publique invalide"));
    }

    /** Jetons propres au projet : inutilisables sur un autre projet ou sur le dashboard. */
    private SdkAuthResponseDTO buildResponse(ProjectUser user, Project project) {
        String accessToken  = jwtUtil.generateSdkAccessToken(user.getEmail(), project.getId());
        String refreshToken = jwtUtil.generateSdkRefreshToken(user.getEmail(), project.getId());

        return SdkAuthResponseDTO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getAccessTokenTtlSeconds())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .build();
    }
}