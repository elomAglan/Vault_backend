package com.vault.vault_backend.repository;

import com.vault.vault_backend.model.ProjectUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;
@Repository
public interface ProjectUserRepository extends JpaRepository<ProjectUser, Long> {
    List<ProjectUser> findAllByProjectId(Long projectId);
    Optional<ProjectUser> findByEmailAndProjectId(String email, Long projectId);
    boolean existsByEmailAndProjectId(String email, Long projectId);
}