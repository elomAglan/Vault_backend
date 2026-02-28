package com.vault.vault_backend.service;

import com.vault.vault_backend.dto.InviteMemberDTO;
import com.vault.vault_backend.dto.InvitationResponseDTO;
import com.vault.vault_backend.dto.TeamMemberResponseDTO;
import com.vault.vault_backend.model.*;
import com.vault.vault_backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TeamService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final TeamInvitationRepository teamInvitationRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final ProjectAccessService projectAccessService;

    // ===================== MEMBRES =====================

    public List<TeamMemberResponseDTO> getMembers(Long projectId) {
        if (!projectAccessService.hasAccess(projectId)) {
            throw new RuntimeException("Accès refusé");
        }
        return projectMemberRepository.findAllByProjectId(projectId)
                .stream()
                .map(this::toMemberDTO)
                .toList();
    }

    // ===================== INVITATIONS =====================

    @Transactional
    public InvitationResponseDTO invite(Long projectId, InviteMemberDTO dto) {
        if (!projectAccessService.isAdminOrOwner(projectId)) {
            throw new RuntimeException("Accès refusé — rôle insuffisant");
        }

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Projet introuvable"));

        if (teamInvitationRepository.existsByEmailAndProjectIdAndStatus(
                dto.getEmail(), projectId, InvitationStatus.PENDING)) {
            throw new RuntimeException("Une invitation est déjà en attente pour cet email");
        }

        userRepository.findByEmail(dto.getEmail()).ifPresent(user -> {
            if (projectMemberRepository.existsByProjectIdAndUserId(projectId, user.getId())) {
                throw new RuntimeException("Cet utilisateur est déjà membre du projet");
            }
        });

        User currentUser = getCurrentUser();

        TeamInvitation invitation = TeamInvitation.builder()
                .email(dto.getEmail())
                .project(project)
                .invitedBy(currentUser)
                .build();

        TeamInvitation saved = teamInvitationRepository.save(invitation);

        emailService.sendTeamInvitation(
                dto.getEmail(),
                project.getName(),
                saved.getToken()
        );

        return toInvitationDTO(saved);
    }

    public List<InvitationResponseDTO> getPendingInvitations(Long projectId) {
        if (!projectAccessService.hasAccess(projectId)) {
            throw new RuntimeException("Accès refusé");
        }
        return teamInvitationRepository
                .findAllByProjectIdAndStatus(projectId, InvitationStatus.PENDING)
                .stream()
                .map(this::toInvitationDTO)
                .toList();
    }

    @Transactional
    public void cancelInvitation(Long projectId, Long invitationId) {
        if (!projectAccessService.isAdminOrOwner(projectId)) {
            throw new RuntimeException("Accès refusé — rôle insuffisant");
        }
        TeamInvitation invitation = teamInvitationRepository.findById(invitationId)
                .orElseThrow(() -> new RuntimeException("Invitation introuvable"));
        invitation.setStatus(InvitationStatus.CANCELLED);
        teamInvitationRepository.save(invitation);
    }

    // ===================== ACCEPTER INVITATION =====================

    @Transactional
    public void acceptInvitation(String token) {
        TeamInvitation invitation = teamInvitationRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Invitation invalide"));

        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new RuntimeException("Cette invitation n'est plus valide");
        }

        if (invitation.getExpiresAt().isBefore(java.time.LocalDateTime.now())) {
            invitation.setStatus(InvitationStatus.EXPIRED);
            teamInvitationRepository.save(invitation);
            throw new RuntimeException("Cette invitation a expiré");
        }

        User user = userRepository.findByEmail(invitation.getEmail())
                .orElseThrow(() -> new RuntimeException("Créez un compte avec cet email pour rejoindre le projet"));

        ProjectMember member = ProjectMember.builder()
                .project(invitation.getProject())
                .user(user)
                .role(MemberRole.MEMBER)
                .build();

        projectMemberRepository.save(member);

        invitation.setStatus(InvitationStatus.ACCEPTED);
        teamInvitationRepository.save(invitation);
    }

    // ===================== MODIFIER RÔLE =====================

    @Transactional
    public TeamMemberResponseDTO changeMemberRole(Long projectId, Long memberId, String role) {
        if (!projectAccessService.isOwner(projectId)) {
            throw new RuntimeException("Seul le propriétaire peut modifier les rôles");
        }

        ProjectMember member = projectMemberRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("Membre introuvable"));

        if (!member.getProject().getId().equals(projectId)) {
            throw new RuntimeException("Accès refusé");
        }

        // Empêcher de modifier le rôle du propriétaire du projet
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Projet introuvable"));

        if (member.getUser().getId().equals(project.getUser().getId())) {
            throw new RuntimeException("Impossible de modifier le rôle du propriétaire");
        }

        // Empêcher de s'auto-modifier
        User currentUser = getCurrentUser();
        if (member.getUser().getId().equals(currentUser.getId())) {
            throw new RuntimeException("Vous ne pouvez pas modifier votre propre rôle");
        }

        member.setRole(MemberRole.valueOf(role.toUpperCase()));
        return toMemberDTO(projectMemberRepository.save(member));
    }
    // ===================== RETIRER MEMBRE =====================

    @Transactional
    public void removeMember(Long projectId, Long memberId) {
        if (!projectAccessService.isAdminOrOwner(projectId)) {
            throw new RuntimeException("Accès refusé — rôle insuffisant");
        }
        ProjectMember member = projectMemberRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("Membre introuvable"));

        if (!member.getProject().getId().equals(projectId)) {
            throw new RuntimeException("Accès refusé");
        }

        projectMemberRepository.delete(member);
    }

    // ===================== UTILITAIRES =====================

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));
    }

    private TeamMemberResponseDTO toMemberDTO(ProjectMember member) {
        return TeamMemberResponseDTO.builder()
                .id(member.getId())
                .firstName(member.getUser().getFirstName())
                .lastName(member.getUser().getLastName())
                .email(member.getUser().getEmail())
                .role(member.getRole().name())
                .joinedAt(member.getJoinedAt())
                .build();
    }

    private InvitationResponseDTO toInvitationDTO(TeamInvitation invitation) {
        return InvitationResponseDTO.builder()
                .id(invitation.getId())
                .email(invitation.getEmail())
                .status(invitation.getStatus().name())
                .createdAt(invitation.getCreatedAt())
                .expiresAt(invitation.getExpiresAt())
                .build();
    }
}