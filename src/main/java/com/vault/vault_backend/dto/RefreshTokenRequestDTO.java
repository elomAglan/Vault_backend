package com.vault.vault_backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RefreshTokenRequestDTO {
    @NotBlank(message = "Le refresh token est obligatoire")
    private String refreshToken;
}