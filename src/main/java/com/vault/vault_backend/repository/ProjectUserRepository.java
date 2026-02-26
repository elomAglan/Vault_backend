package com.vault.vault_backend.repository;

import com.vault.vault_backend.model.ProjectUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ProjectUserRepository extends JpaRepository<ProjectUser, Long> {

    /* =========================================================
       BASIC QUERIES
       ========================================================= */

    List<ProjectUser> findAllByProjectId(Long projectId);

    Optional<ProjectUser> findByEmailAndProjectId(String email, Long projectId);

    boolean existsByEmailAndProjectId(String email, Long projectId);

    /* =========================================================
       SEARCH
       ========================================================= */

    @Query("""
        SELECT u
        FROM ProjectUser u
        WHERE u.project.id = :projectId
        AND (
            LOWER(u.firstName) LIKE LOWER(CONCAT('%', :query, '%')) OR
            LOWER(u.lastName)  LIKE LOWER(CONCAT('%', :query, '%')) OR
            LOWER(u.email)     LIKE LOWER(CONCAT('%', :query, '%'))
        )
    """)
    Page<ProjectUser> searchByProjectId(
            @Param("projectId") Long projectId,
            @Param("query") String query,
            Pageable pageable
    );

    /* =========================================================
       RECENT USERS
       ========================================================= */

    @Query("""
        SELECT u
        FROM ProjectUser u
        WHERE u.project.id = :projectId
        ORDER BY u.createdAt DESC
    """)
    List<ProjectUser> findRecentByProjectId(
            @Param("projectId") Long projectId,
            Pageable pageable
    );

    /* =========================================================
       DASHBOARD STATS
       ========================================================= */

    // total users for owner (corrected)
    @Query("""
        SELECT COUNT(u)
        FROM ProjectUser u
        JOIN u.project p
        JOIN p.user owner
        WHERE owner.email = :email
    """)
    long countAllByOwnerEmail(@Param("email") String email);

    /*
       IMPORTANT:
       Must match DashboardService

       row[0] -> month (1-12)
       row[1] -> count
    */
    @Query("""
        SELECT FUNCTION('MONTH', u.createdAt),
               COUNT(u)
        FROM ProjectUser u
        JOIN u.project p
        JOIN p.user owner
        WHERE owner.email = :email
          AND u.createdAt >= :since
        GROUP BY FUNCTION('MONTH', u.createdAt)
        ORDER BY FUNCTION('MONTH', u.createdAt)
    """)
    List<Object[]> countUsersByMonth(
            @Param("email") String email,
            @Param("since") LocalDateTime since
    );
}