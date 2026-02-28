package com.vault.vault_backend.repository;

import com.vault.vault_backend.model.ProjectMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectMemberRepository extends JpaRepository<ProjectMember, Long> {
    List<ProjectMember> findAllByProjectId(Long projectId);
    Optional<ProjectMember> findByProjectIdAndUserId(Long projectId, Long userId);
    List<ProjectMember> findAllByUserId(Long userId);
    boolean existsByProjectIdAndUserId(Long projectId, Long userId);
    void deleteAllByProjectId(Long projectId);
}