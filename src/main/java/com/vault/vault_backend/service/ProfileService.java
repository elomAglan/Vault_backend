package com.vault.vault_backend.service;

import com.vault.vault_backend.dto.ChangePasswordDTO;
import com.vault.vault_backend.dto.ProfileResponseDTO;
import com.vault.vault_backend.dto.UpdateProfileDTO;
import com.vault.vault_backend.model.User;
import com.vault.vault_backend.repository.UserRepository;
import com.vault.vault_backend.repository.TokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final TokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;

    // ===================== GET PROFILE =====================

    public ProfileResponseDTO getProfile() {
        User user = getCurrentUser();
        return toDTO(user);
    }

    // ===================== UPDATE PROFILE =====================

    @Transactional
    public ProfileResponseDTO updateProfile(UpdateProfileDTO dto) {
        User user = getCurrentUser();

        // Vérifier si le nouvel email est déjà pris par quelqu'un d'autre
        if (!user.getEmail().equals(dto.getEmail())) {
            if (userRepository.existsByEmail(dto.getEmail())) {
                throw new RuntimeException("Cet email est déjà utilisé");
            }
        }

        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getLastName());
        user.setEmail(dto.getEmail());

        return toDTO(userRepository.save(user));
    }

    // ===================== CHANGE PASSWORD =====================

    @Transactional
    public void changePassword(ChangePasswordDTO dto) {
        User user = getCurrentUser();

        if (!passwordEncoder.matches(dto.getCurrentPassword(), user.getPassword())) {
            throw new BadCredentialsException("Mot de passe actuel incorrect");
        }

        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        userRepository.save(user);

        // Révoquer tous les tokens pour forcer la reconnexion
        tokenRepository.revokeAllUserTokens(user.getId());
    }

    // ===================== UTILITAIRES =====================

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));
    }

    private ProfileResponseDTO toDTO(User user) {
        return ProfileResponseDTO.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .createdAt(user.getCreatedAt())
                .build();
    }
}