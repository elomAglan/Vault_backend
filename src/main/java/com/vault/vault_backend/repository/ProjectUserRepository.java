package com.vault.vault_backend.repository;

import com.vault.vault_backend.model.ProjectUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectUserRepository extends JpaRepository<ProjectUser, Long> {

    List<ProjectUser> findAllByProjectId(Long projectId);

    Optional<ProjectUser> findByEmailAndProjectId(String email, Long projectId);

    boolean existsByEmailAndProjectId(String email, Long projectId);

    @Query("SELECT u FROM ProjectUser u WHERE u.project.id = :projectId AND " +
            "(LOWER(u.firstName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(u.lastName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<ProjectUser> searchByProjectId(
            @Param("projectId") Long projectId,
            @Param("query") String query,
            Pageable pageable
    );

    @Query("SELECT u FROM ProjectUser u WHERE u.project.id = :projectId " +
            "ORDER BY u.createdAt DESC")
    List<ProjectUser> findRecentByProjectId(
            @Param("projectId") Long projectId,
            Pageable pageable
    );
}