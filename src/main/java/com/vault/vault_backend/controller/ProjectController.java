package com.vault.vault_backend.controller;

import com.vault.vault_backend.dto.CreateProjectDTO;
import com.vault.vault_backend.dto.ProjectResponseDTO;
import com.vault.vault_backend.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@Tag(name = "Projets", description = "Gestion des projets")
@SecurityRequirement(name = "Bearer Auth")
public class ProjectController {

    private final ProjectService projectService;

    @PostMapping
    @Operation(summary = "Créer un projet")
    public ResponseEntity<ProjectResponseDTO> create(@Valid @RequestBody CreateProjectDTO dto) {
        return ResponseEntity.ok(projectService.createProject(dto));
    }

    @GetMapping
    @Operation(summary = "Lister mes projets")
    public ResponseEntity<List<ProjectResponseDTO>> getAll() {
        return ResponseEntity.ok(projectService.getMyProjects());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un projet")
    public ResponseEntity<String> delete(@PathVariable Long id) {
        projectService.deleteProject(id);
        return ResponseEntity.ok("Projet supprimé");
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un projet")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<ProjectResponseDTO> updateProject(
            @PathVariable Long id,
            @Valid @RequestBody CreateProjectDTO dto
    ) {
        return ResponseEntity.ok(projectService.updateProject(id, dto));
    }


}