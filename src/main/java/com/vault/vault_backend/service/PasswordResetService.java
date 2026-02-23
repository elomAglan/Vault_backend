package com.vault.vault_backend.service;

import com.vault.vault_backend.model.PasswordResetToken;
import com.vault.vault_backend.repository.PasswordResetTokenRepository;
import com.vault.vault_backend.repository.TokenRepository;
import com.vault.vault_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final UserRepository userRepository;
    private final TokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    // ===================== DEMANDE DE RESET =====================

    @Transactional
    public void requestReset(String email) {
        // Vérifier si l'utilisateur existe
        // On ne révèle pas si l'email existe ou non pour la sécurité
        userRepository.findByEmail(email).ifPresent(user -> {
            // Supprimer les anciens tokens
            passwordResetTokenRepository.deleteAllByEmail(email);

            // Créer un nouveau token
            PasswordResetToken resetToken = PasswordResetToken.builder()
                    .email(email)
                    .build();

            PasswordResetToken saved = passwordResetTokenRepository.save(resetToken);

            // Envoyer l'email
            emailService.sendPasswordReset(email, saved.getToken());
        });
    }

    // ===================== RESET DU MOT DE PASSE =====================

    @Transactional
    public void resetPassword(String token, String newPassword) {
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Token invalide"));

        if (resetToken.isUsed()) {
            throw new RuntimeException("Ce lien a déjà été utilisé");
        }

        if (resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Ce lien a expiré");
        }

        userRepository.findByEmail(resetToken.getEmail()).ifPresent(user -> {
            user.setPassword(passwordEncoder.encode(newPassword));
            userRepository.save(user);

            // Révoquer tous les tokens JWT
            tokenRepository.revokeAllUserTokens(user.getId());
        });

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);
    }
}