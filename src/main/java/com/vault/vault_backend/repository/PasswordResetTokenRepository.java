package com.vault.vault_backend.repository;

import com.vault.vault_backend.model.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByToken(String token);
    /** Anciens liens d'un compte du dashboard. */
    void deleteAllByEmailAndProjectIdIsNull(String email);

    /** Anciens liens d'un utilisateur d'un projet SDK. */
    void deleteAllByEmailAndProjectId(String email, Long projectId);
}