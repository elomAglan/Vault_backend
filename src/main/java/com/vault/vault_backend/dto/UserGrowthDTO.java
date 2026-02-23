package com.vault.vault_backend.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserGrowthDTO {
    private String month;
    private long users;
}