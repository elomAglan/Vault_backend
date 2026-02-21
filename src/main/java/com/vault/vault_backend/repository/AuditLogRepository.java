package com.vault.vault_backend.repository;

import com.vault.vault_backend.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findAllByUserIdOrderByTimestampDesc(Long userId);

    List<AuditLog> findAllByAction(String action);
}