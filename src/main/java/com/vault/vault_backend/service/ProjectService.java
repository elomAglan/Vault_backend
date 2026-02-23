package com.vault.vault_backend.service;

import com.vault.vault_backend.dto.CreateProjectDTO;
import com.vault.vault_backend.dto.ProjectResponseDTO;
import com.vault.vault_backend.model.Project;
import com.vault.vault_backend.model.User;
import com.vault.vault_backend.repository.ProjectRepository;
import com.vault.vault_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    // ===================== CRÉER =====================

    @Transactional
    public ProjectResponseDTO createProject(CreateProjectDTO dto) {
        User user = getCurrentUser();

        if (projectRepository.existsByNameAndUserId(dto.getName(), user.getId())) {
            throw new RuntimeException("Un projet avec ce nom existe déjà");
        }

        Project project = Project.builder()
                .name(dto.getName())
                .publicKey("pk_" + UUID.randomUUID().toString().replace("-", ""))
                .secretKey("sk_" + UUID.randomUUID().toString().replace("-", ""))
                .authProviders(dto.getAuthProviders())
                .theme(dto.getTheme())
                .primaryColor(dto.getPrimaryColor())
                .user(user)
                .build();

        projectRepository.save(project);
        return toDTO(project);
    }

    // ===================== LISTER =====================

    public List<ProjectResponseDTO> getMyProjects() {
        User user = getCurrentUser();
        return projectRepository.findAllByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toDTO)
                .toList();
    }

    // ===================== SUPPRIMER =====================

    @Transactional
    public void deleteProject(Long projectId) {
        User user = getCurrentUser();
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Projet introuvable"));

        if (!project.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Accès refusé");
        }

        projectRepository.delete(project);
    }

    // ===================== UTILITAIRES =====================

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));
    }

    private ProjectResponseDTO toDTO(Project project) {
        return ProjectResponseDTO.builder()
                .id(project.getId())
                .name(project.getName())
                .publicKey(project.getPublicKey())
                .secretKey(project.getSecretKey())
                .authProviders(project.getAuthProviders())
                .theme(project.getTheme())
                .primaryColor(project.getPrimaryColor())
                .createdAt(project.getCreatedAt())
                .build();
    }

    private ProjectResponseDTO mapToDTO(Project project) {
        return ProjectResponseDTO.builder()
                .id(project.getId())
                .name(project.getName())
                .publicKey(project.getPublicKey())
                .secretKey(project.getSecretKey())
                .authProviders(project.getAuthProviders())
                .theme(project.getTheme())
                .primaryColor(project.getPrimaryColor())
                .createdAt(project.getCreatedAt())
                .build();
    }

    @Transactional
    public ProjectResponseDTO updateProject(Long id, CreateProjectDTO dto) {
        User user = getCurrentUser();
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Projet introuvable"));

        if (!project.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Accès refusé");
        }

        project.setName(dto.getName());
        project.setAuthProviders(dto.getAuthProviders());
        project.setTheme(dto.getTheme());
        project.setPrimaryColor(dto.getPrimaryColor());

        Project updated = projectRepository.save(project);
        return mapToDTO(updated);
    }
}