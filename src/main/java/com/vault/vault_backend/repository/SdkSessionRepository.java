package com.vault.vault_backend.repository;

import com.vault.vault_backend.model.SdkSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SdkSessionRepository extends JpaRepository<SdkSession, Long> {

    /* =========================================================
       BASIC QUERIES
       ========================================================= */

    Page<SdkSession> findAllByProjectIdOrderByCreatedAtDesc(Long projectId, Pageable pageable);

    List<SdkSession> findAllByProjectIdAndEmail(Long projectId, String email);


    /* =========================================================
       DASHBOARD STATS
       ========================================================= */

    // Active sessions
    @Query("""
        SELECT COUNT(s)
        FROM SdkSession s
        JOIN Project p ON p.id = s.projectId
        WHERE p.user.email = :email
        AND s.active = true
    """)
    long countActiveSessions(@Param("email") String email);


    // Total logins
    @Query("""
        SELECT COUNT(s)
        FROM SdkSession s
        JOIN Project p ON p.id = s.projectId
        WHERE p.user.email = :email
    """)
    long countTotalLogins(@Param("email") String email);


    /*
       IMPORTANT — must match DashboardService:

       row[0] -> LocalDate
       row[1] -> count
    */
    @Query("""
        SELECT FUNCTION('DATE', s.createdAt),
               COUNT(s)
        FROM SdkSession s
        JOIN Project p ON p.id = s.projectId
        WHERE p.user.email = :email
        AND s.createdAt >= :since
        GROUP BY FUNCTION('DATE', s.createdAt)
        ORDER BY FUNCTION('DATE', s.createdAt)
    """)
    List<Object[]> countLoginsByDay(
            @Param("email") String email,
            @Param("since") LocalDateTime since
    );
}