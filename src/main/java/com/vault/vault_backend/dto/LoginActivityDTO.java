package com.vault.vault_backend.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LoginActivityDTO {
    private String date;
    private long logins;
}