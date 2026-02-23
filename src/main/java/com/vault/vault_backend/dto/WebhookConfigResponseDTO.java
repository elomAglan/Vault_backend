package com.vault.vault_backend.dto;

import com.vault.vault_backend.model.WebhookEvent;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class WebhookConfigResponseDTO {
    private Long id;
    private String url;
    private String secret;
    private boolean enabled;
    private List<WebhookEvent> events;
    private LocalDateTime createdAt;
}