package com.vault.vault_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SdkForgotPasswordDTO {
    @Email @NotBlank
    private String email;
}