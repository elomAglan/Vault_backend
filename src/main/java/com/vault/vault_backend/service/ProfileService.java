package com.vault.vault_backend.service;

import com.vault.vault_backend.exception.ApiException;
import com.vault.vault_backend.dto.ChangePasswordDTO;
import com.vault.vault_backend.dto.ProfileResponseDTO;
import com.vault.vault_backend.dto.UpdateProfileDTO;
import com.vault.vault_backend.dto.UpdateSettingsDTO;
import com.vault.vault_backend.model.User;
import com.vault.vault_backend.repository.ProjectRepository;
import com.vault.vault_backend.repository.TokenRepository;
import com.vault.vault_backend.repository.UserRepository;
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
    private final ProjectRepository projectRepository;
    private final PasswordEncoder passwordEncoder;

    // ===================== GET PROFILE =====================

    public ProfileResponseDTO getProfile() {
        return toDTO(getCurrentUser());
    }

    // ===================== UPDATE PROFILE =====================

    @Transactional
    public ProfileResponseDTO updateProfile(UpdateProfileDTO dto) {
        User user = getCurrentUser();

        if (!user.getEmail().equals(dto.getEmail())) {
            if (userRepository.existsByEmail(dto.getEmail())) {
                throw ApiException.conflict("Cet email est déjà utilisé");
            }
        }

        boolean emailChanged = !user.getEmail().equals(dto.getEmail());

        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getLastName());
        user.setEmail(dto.getEmail());
        User saved = userRepository.save(user);

        // Les jetons portent l'ancien email : on les révoque, l'utilisateur se reconnecte
        if (emailChanged) {
            tokenRepository.revokeAllUserTokens(user.getId());
        }

        return toDTO(saved);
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

        tokenRepository.revokeAllUserTokens(user.getId());
    }

    // ===================== GET SETTINGS =====================

    public ProfileResponseDTO getSettings() {
        return toDTO(getCurrentUser());
    }

    // ===================== UPDATE SETTINGS =====================

    @Transactional
    public ProfileResponseDTO updateSettings(UpdateSettingsDTO dto) {
        User user = getCurrentUser();
        user.setCompanyName(dto.getCompanyName());
        user.setWebsite(dto.getWebsite());
        user.setSupportEmail(dto.getSupportEmail());
        user.setDescription(dto.getDescription());
        return toDTO(userRepository.save(user));
    }

    // ===================== DELETE ACCOUNT =====================

    @Transactional
    public void deleteAccount() {
        User user = getCurrentUser();
        tokenRepository.revokeAllUserTokens(user.getId());
        projectRepository.deleteAllByUserId(user.getId());
        userRepository.delete(user);
    }

    // ===================== UTILITAIRES =====================

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> ApiException.notFound("Utilisateur introuvable"));
    }

    private ProfileResponseDTO toDTO(User user) {
        return ProfileResponseDTO.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .createdAt(user.getCreatedAt())
                .companyName(user.getCompanyName())
                .website(user.getWebsite())
                .supportEmail(user.getSupportEmail())
                .description(user.getDescription())
                .build();
    }
}