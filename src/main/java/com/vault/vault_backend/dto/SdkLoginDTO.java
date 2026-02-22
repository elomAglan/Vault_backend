package com.vault.vault_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SdkLoginDTO {

    @Email
    @NotBlank
    private String email;

    @NotBlank
    private String password;
}