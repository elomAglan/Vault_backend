package com.vault.vault_backend.service;

import com.vault.vault_backend.exception.ApiException;
import com.vault.vault_backend.dto.CreateProjectDTO;
import com.vault.vault_backend.dto.ProjectResponseDTO;
import com.vault.vault_backend.model.*;
import com.vault.vault_backend.repository.*;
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
    private final TeamInvitationRepository teamInvitationRepository;

    // ===================== CRÉER =====================

    @Transactional
    public ProjectResponseDTO createProject(CreateProjectDTO dto) {
        User user = getCurrentUser();

        if (projectRepository.existsByNameAndUserId(dto.getName(), user.getId())) {
            throw ApiException.conflict("Un projet avec ce nom existe déjà");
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
        if (!projectAccessService.isAdminOrOwner(id)) {
            throw ApiException.forbidden("Accès refusé — rôle insuffisant");
        }

        Project project = projectRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Projet introuvable"));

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
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> ApiException.notFound("Projet introuvable"));

        User currentUser = getCurrentUser();
        if (!project.getUser().getId().equals(currentUser.getId())) {
            throw ApiException.forbidden("Seul le propriétaire peut supprimer un projet");
        }

        // Supprimer TOUTES les invitations (tous statuts)
        teamInvitationRepository.deleteAllByProjectId(projectId);

        // Supprimer tous les membres
        projectMemberRepository.deleteAllByProjectId(projectId);

        // Supprimer le projet
        projectRepository.delete(project);
    }
    // ===================== UTILITAIRES =====================

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> ApiException.notFound("Utilisateur introuvable"));
    }

    private ProjectResponseDTO toDTO(Project project, Long currentUserId) {
        boolean isOwner = project.getUser().getId().equals(currentUserId);

        // Admin ou Owner peuvent voir la secretKey
        boolean isAdminOrOwner = isOwner || projectMemberRepository
                .findByProjectIdAndUserId(project.getId(), currentUserId)
                .map(m -> m.getRole() == MemberRole.ADMIN)
                .orElse(false);

        return ProjectResponseDTO.builder()
                .id(project.getId())
                .name(project.getName())
                .publicKey(project.getPublicKey())
                .secretKey(isAdminOrOwner ? project.getSecretKey() : null)
                .authProviders(project.getAuthProviders())
                .theme(project.getTheme())
                .primaryColor(project.getPrimaryColor())
                .createdAt(project.getCreatedAt())
                .owner(isOwner)
                .build();
    }
}