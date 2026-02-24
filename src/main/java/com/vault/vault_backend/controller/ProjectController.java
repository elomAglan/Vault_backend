package com.vault.vault_backend.controller;

import com.vault.vault_backend.dto.CreateProjectDTO;
import com.vault.vault_backend.dto.ProjectResponseDTO;
import com.vault.vault_backend.service.ProjectAccessService;
import com.vault.vault_backend.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@Tag(name = "Projets", description = "Gestion des projets")
@SecurityRequirement(name = "bearerAuth")
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectAccessService projectAccessService;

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

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un projet")
    public ResponseEntity<ProjectResponseDTO> updateProject(
            @PathVariable Long id,
            @Valid @RequestBody CreateProjectDTO dto
    ) {
        return ResponseEntity.ok(projectService.updateProject(id, dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un projet")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        projectService.deleteProject(id);
        return ResponseEntity.ok(Map.of("message", "Projet supprimé"));
    }

    @GetMapping("/{id}/my-role")
    @Operation(summary = "Obtenir mon rôle sur un projet")
    public ResponseEntity<?> getMyRole(@PathVariable Long id) {
        String role = projectAccessService.getRole(id);
        if (role == null) return ResponseEntity.status(403).build();
        return ResponseEntity.ok(Map.of("role", role));
    }
}