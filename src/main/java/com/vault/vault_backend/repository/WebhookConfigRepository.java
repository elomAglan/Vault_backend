package com.vault.vault_backend.repository;

import com.vault.vault_backend.model.WebhookConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface WebhookConfigRepository extends JpaRepository<WebhookConfig, Long> {
    List<WebhookConfig> findAllByProjectId(Long projectId);
    Optional<WebhookConfig> findByIdAndProjectId(Long id, Long projectId);
}