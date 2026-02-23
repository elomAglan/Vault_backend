package com.vault.vault_backend.dto;

import com.vault.vault_backend.model.WebhookEvent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import java.util.List;

@Data
public class WebhookConfigDTO {

    @NotBlank
    private String url;

    @NotEmpty
    private List<WebhookEvent> events;

    private boolean enabled = true;
}