package com.vault.vault_backend.dto;

import lombok.Data;

@Data
public class UpdateSettingsDTO {
    private String companyName;
    private String website;
    private String supportEmail;
    private String description;
}