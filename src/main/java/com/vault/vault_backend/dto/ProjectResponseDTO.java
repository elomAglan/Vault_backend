package com.vault.vault_backend.dto;

import com.vault.vault_backend.model.AuthProvider;
import com.vault.vault_backend.model.Project.Theme;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ProjectResponseDTO {
    private Long id;
    private String name;
    private String publicKey;
    private String secretKey;
    private List<AuthProvider> authProviders;
    private Theme theme;
    private String primaryColor;
    private LocalDateTime createdAt;
    private boolean owner;
}