package com.vault.vault_backend.repository;

import com.vault.vault_backend.model.ProjectUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface ProjectUserRepository extends JpaRepository<ProjectUser, Long> {
    Optional<ProjectUser> findByEmailAndProjectId(String email, Long projectId);
    boolean existsByEmailAndProjectId(String email, Long projectId);
}