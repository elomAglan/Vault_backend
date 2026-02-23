package com.vault.vault_backend.controller;

import com.vault.vault_backend.dto.ChangePasswordDTO;
import com.vault.vault_backend.dto.ProfileResponseDTO;
import com.vault.vault_backend.dto.UpdateProfileDTO;
import com.vault.vault_backend.service.ProfileService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Profile")
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    public ResponseEntity<ProfileResponseDTO> getProfile() {
        return ResponseEntity.ok(profileService.getProfile());
    }

    @PutMapping
    public ResponseEntity<ProfileResponseDTO> updateProfile(
            @Valid @RequestBody UpdateProfileDTO dto
    ) {
        return ResponseEntity.ok(profileService.updateProfile(dto));
    }

    @PutMapping("/change-password")
    public ResponseEntity<?> changePassword(
            @Valid @RequestBody ChangePasswordDTO dto
    ) {
        profileService.changePassword(dto);
        return ResponseEntity.ok(Map.of("message", "Mot de passe modifié avec succès"));
    }
}