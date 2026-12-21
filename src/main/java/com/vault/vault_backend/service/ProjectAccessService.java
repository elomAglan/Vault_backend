package com.vault.vault_backend.service;

import com.vault.vault_backend.model.MemberRole;
import com.vault.vault_backend.model.Project;
import com.vault.vault_backend.model.ProjectMember;
import com.vault.vault_backend.repository.ProjectMemberRepository;
import com.vault.vault_backend.repository.ProjectRepository;
import com.vault.vault_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ProjectAccessService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;

    // Vérifie si l'utilisateur est OWNER du projet
    public boolean isOwner(Long projectId) {
        String email = getCurrentEmail();
        return projectRepository.findById(projectId)
                .map(p -> p.getUser().getEmail().equals(email))
                .orElse(false);
    }

    // Vérifie si l'utilisateur est OWNER ou ADMIN
    public boolean isAdminOrOwner(Long projectId) {
        if (isOwner(projectId)) return true;
        String email = getCurrentEmail();
        return userRepository.findByEmail(email)
                .flatMap(user -> projectMemberRepository.findByProjectIdAndUserId(projectId, user.getId()))
                .map(member -> member.getRole() == MemberRole.ADMIN)
                .orElse(false);
    }

    // Vérifie si l'utilisateur a accès au projet (owner, admin ou member)
    public boolean hasAccess(Long projectId) {
        if (isOwner(projectId)) return true;
        String email = getCurrentEmail();
        return userRepository.findByEmail(email)
                .flatMap(user -> projectMemberRepository.findByProjectIdAndUserId(projectId, user.getId()))
                .isPresent();
    }

    // Retourne le rôle de l'utilisateur sur le projet
    public String getRole(Long projectId) {
        if (isOwner(projectId)) return "OWNER";
        String email = getCurrentEmail();
        return userRepository.findByEmail(email)
                .flatMap(user -> projectMemberRepository.findByProjectIdAndUserId(projectId, user.getId()))
                .map(member -> member.getRole().name())
                .orElse(null);
    }

    private String getCurrentEmail() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}