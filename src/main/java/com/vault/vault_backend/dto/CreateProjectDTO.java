package com.vault.vault_backend.dto;

import com.vault.vault_backend.model.AuthProvider;
import com.vault.vault_backend.model.Project.Theme;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

@Data
public class CreateProjectDTO {

    @NotBlank(message = "Le nom du projet est obligatoire")
    private String name;

    @NotEmpty(message = "Au moins un fournisseur d'auth est requis")
    private List<AuthProvider> authProviders;

    @NotNull(message = "Le thème est obligatoire")
    private Theme theme;

    @NotBlank(message = "La couleur primaire est obligatoire")
    private String primaryColor;
}