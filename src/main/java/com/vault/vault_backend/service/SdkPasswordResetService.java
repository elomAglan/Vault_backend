package com.vault.vault_backend.service;

import com.vault.vault_backend.exception.ApiException;
import com.vault.vault_backend.model.PasswordResetToken;
import com.vault.vault_backend.model.Project;
import com.vault.vault_backend.model.ProjectUser;
import com.vault.vault_backend.repository.PasswordResetTokenRepository;
import com.vault.vault_backend.repository.ProjectRepository;
import com.vault.vault_backend.repository.ProjectUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class SdkPasswordResetService {

    private final ProjectRepository projectRepository;
    private final ProjectUserRepository projectUserRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    // ===================== DEMANDE RESET =====================

    @Transactional
    public void forgotPassword(String publicKey, String email) {
        Project project = projectRepository.findByPublicKey(publicKey)
                .orElseThrow(() -> ApiException.notFound("Clé publique invalide"));

        // On ne révèle pas si l'email existe
        projectUserRepository.findByEmailAndProjectId(email, project.getId())
                .ifPresent(user -> {
                    // Supprimer anciens tokens
                    passwordResetTokenRepository.deleteAllByEmailAndProjectId(email, project.getId());

                    // Créer nouveau token
                    PasswordResetToken token = PasswordResetToken.builder()
                            .email(email)
                            .projectId(project.getId())
                            .build();
                    PasswordResetToken saved = passwordResetTokenRepository.save(token);

                    // Envoyer email avec l'URL de redirect du projet
                    String resetUrl = project.getRedirectUrl() != null
                            ? project.getRedirectUrl()
                            : "http://localhost:3000";

                    emailService.sendSdkPasswordReset(
                            email,
                            project.getName(),
                            saved.getToken(),
                            resetUrl
                    );
                });
    }

    // ===================== RESET =====================

    @Transactional
    public void resetPassword(String publicKey, String token, String newPassword) {
        Project project = projectRepository.findByPublicKey(publicKey)
                .orElseThrow(() -> ApiException.notFound("Clé publique invalide"));

        // Le lien doit avoir été émis pour CE projet
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(token)
                .filter(t -> project.getId().equals(t.getProjectId()))
                .orElseThrow(() -> ApiException.badRequest("Token invalide"));

        if (resetToken.isUsed()) {
            throw ApiException.badRequest("Ce lien a déjà été utilisé");
        }

        if (resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw ApiException.badRequest("Ce lien a expiré");
        }

        projectUserRepository.findByEmailAndProjectId(resetToken.getEmail(), project.getId()).ifPresent(user -> {
            user.setPassword(passwordEncoder.encode(newPassword));
            projectUserRepository.save(user);
        });

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);
    }
}