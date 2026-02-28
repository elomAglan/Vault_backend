package com.vault.vault_backend.repository;

import com.vault.vault_backend.model.InvitationStatus;
import com.vault.vault_backend.model.TeamInvitation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeamInvitationRepository extends JpaRepository<TeamInvitation, Long> {
    List<TeamInvitation> findAllByProjectIdAndStatus(Long projectId, InvitationStatus status);
    Optional<TeamInvitation> findByToken(String token);
    boolean existsByEmailAndProjectIdAndStatus(String email, Long projectId, InvitationStatus status);
    void deleteAllByProjectId(Long projectId);
}