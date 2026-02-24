package com.vault.vault_backend.service;

import com.vault.vault_backend.dto.CreateProjectDTO;
import com.vault.vault_backend.dto.ProjectResponseDTO;
import com.vault.vault_backend.model.Project;
import com.vault.vault_backend.model.ProjectMember;
import com.vault.vault_backend.model.User;
import com.vault.vault_backend.repository.ProjectMemberRepository;
import com.vault.vault_backend.repository.ProjectRepository;
import com.vault.vault_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectAccessService projectAccessService;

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
        return toDTO(project, user.getId());
    }

    // ===================== LISTER =====================

    public List<ProjectResponseDTO> getMyProjects() {
        User user = getCurrentUser();

        List<Project> ownedProjects = projectRepository
                .findAllByUserIdOrderByCreatedAtDesc(user.getId());

        List<Project> memberProjects = projectMemberRepository
                .findAllByUserId(user.getId())
                .stream()
                .map(ProjectMember::getProject)
                .toList();

        return Stream.concat(ownedProjects.stream(), memberProjects.stream())
                .distinct()
                .map(p -> toDTO(p, user.getId()))
                .toList();
    }

    // ===================== MODIFIER =====================

    @Transactional
    public ProjectResponseDTO updateProject(Long id, CreateProjectDTO dto) {
        if (!projectAccessService.isOwner(id)) {
            throw new RuntimeException("Seul le propriétaire peut modifier un projet");
        }

        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Projet introuvable"));

        project.setName(dto.getName());
        project.setAuthProviders(dto.getAuthProviders());
        project.setTheme(dto.getTheme());
        project.setPrimaryColor(dto.getPrimaryColor());

        User user = getCurrentUser();
        return toDTO(projectRepository.save(project), user.getId());
    }

    // ===================== SUPPRIMER =====================

    @Transactional
    public void deleteProject(Long projectId) {
        if (!projectAccessService.isOwner(projectId)) {
            throw new RuntimeException("Seul le propriétaire peut supprimer un projet");
        }

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Projet introuvable"));

        projectRepository.delete(project);
    }

    // ===================== UTILITAIRES =====================

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));
    }

    private ProjectResponseDTO toDTO(Project project, Long currentUserId) {
        // On vérifie si l'utilisateur actuel est le propriétaire
        boolean isOwner = project.getUser().getId().equals(currentUserId);

        return ProjectResponseDTO.builder()
                .id(project.getId())
                .name(project.getName())
                .publicKey(project.getPublicKey())
                // CONDITION : Si c'est le propriétaire, on envoie la clé, sinon null
                .secretKey(isOwner ? project.getSecretKey() : null)
                .authProviders(project.getAuthProviders())
                .theme(project.getTheme())
                .primaryColor(project.getPrimaryColor())
                .createdAt(project.getCreatedAt())
                .owner(isOwner)
                .build();
    }
}