package com.vault.vault_backend.repository;

import com.vault.vault_backend.model.SdkSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

import java.util.List;

@Repository
public interface SdkSessionRepository extends JpaRepository<SdkSession, Long> {
    Page<SdkSession> findAllByProjectIdOrderByCreatedAtDesc(Long projectId, Pageable pageable);
    List<SdkSession> findAllByProjectIdAndEmail(Long projectId, String email);
    @Query("SELECT COUNT(s) FROM SdkSession s WHERE s.projectId IN " +
            "(SELECT p.id FROM Project p WHERE p.user.email = :email) " +
            "AND s.active = true")
    long countActiveSessions(@Param("email") String email);

    @Query("SELECT COUNT(s) FROM SdkSession s WHERE s.projectId IN " +
            "(SELECT p.id FROM Project p WHERE p.user.email = :email)")
    long countTotalLogins(@Param("email") String email);

    @Query("SELECT FUNCTION('DATE', s.createdAt) as date, COUNT(s) as count " +
            "FROM SdkSession s WHERE s.projectId IN " +
            "(SELECT p.id FROM Project p WHERE p.user.email = :email) " +
            "AND s.createdAt >= :since " +
            "GROUP BY FUNCTION('DATE', s.createdAt) " +
            "ORDER BY date ASC")
    List<Object[]> countLoginsByDay(@Param("email") String email, @Param("since") LocalDateTime since);
}

