package com.vault.vault_backend.service;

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
            throw new RuntimeException("Email déjà utilisé dans ce projet");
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

        return buildResponse(user);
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
            throw new RuntimeException("Compte désactivé");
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

        return buildResponse(user);
    }

    // ===================== UTILITAIRES =====================

    private Project getProjectByPublicKey(String publicKey) {
        return projectRepository.findByPublicKey(publicKey)
                .orElseThrow(() -> new RuntimeException("Clé publique invalide"));
    }

    private SdkAuthResponseDTO buildResponse(ProjectUser user) {
        String accessToken  = jwtUtil.generateAccessToken(user.getEmail(), "USER");
        String refreshToken = jwtUtil.generateRefreshToken(user.getEmail());

        return SdkAuthResponseDTO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(900)
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .build();
    }
}