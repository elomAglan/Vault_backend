package com.vault.vault_backend.repository;

import com.vault.vault_backend.model.Token;
import com.vault.vault_backend.model.Token.TokenType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface TokenRepository extends JpaRepository<Token, Long> {

    Optional<Token> findByToken(String token);

    List<Token> findAllByUserId(Long userId);

    @Query("SELECT t FROM Token t WHERE t.user.id = :userId AND t.tokenType = :tokenType AND t.expired = false AND t.revoked = false")
    List<Token> findAllValidTokensByUserAndType(Long userId, TokenType tokenType);

    @Modifying
    @Query("UPDATE Token t SET t.expired = true, t.revoked = true WHERE t.user.id = :userId")
    void revokeAllUserTokens(Long userId);
}