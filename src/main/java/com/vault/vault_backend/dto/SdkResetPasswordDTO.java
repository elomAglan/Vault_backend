package com.vault.vault_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SdkResetPasswordDTO {
    @NotBlank
    private String token;
    @NotBlank @Size(min = 8)
    private String newPassword;
}