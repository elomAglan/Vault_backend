package com.vault.vault_backend.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class SdkSessionResponseDTO {
    private Long id;
    private String email;
    private String ipAddress;
    private String userAgent;
    private boolean active;
    private LocalDateTime createdAt;
}