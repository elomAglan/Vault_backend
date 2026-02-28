package com.vault.vault_backend.repository;

import com.vault.vault_backend.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findAllByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Project> findByPublicKey(String publicKey);
    Optional<Project> findBySecretKey(String secretKey);
    void deleteAllByUserId(Long userId);
    boolean existsByNameAndUserId(String name, Long userId);
    long countByUserEmail(String email);

}