package com.vault.vault_backend.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SdkAuthResponseDTO {
    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private long expiresIn;
    private String email;
    private String firstName;
    private String lastName;
}