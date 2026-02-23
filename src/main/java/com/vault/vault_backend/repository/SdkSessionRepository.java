package com.vault.vault_backend.repository;

import com.vault.vault_backend.model.SdkSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SdkSessionRepository extends JpaRepository<SdkSession, Long> {
    Page<SdkSession> findAllByProjectIdOrderByCreatedAtDesc(Long projectId, Pageable pageable);
    List<SdkSession> findAllByProjectIdAndEmail(Long projectId, String email);
}