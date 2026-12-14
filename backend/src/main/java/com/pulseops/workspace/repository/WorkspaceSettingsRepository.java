package com.pulseops.workspace.repository;

import com.pulseops.workspace.domain.WorkspaceSettings;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repository for the singleton installation workspace_settings row.
 */
public interface WorkspaceSettingsRepository extends JpaRepository<WorkspaceSettings, UUID> {

    UUID SINGLETON_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM WorkspaceSettings w WHERE w.id = :id")
    Optional<WorkspaceSettings> findByIdForUpdate(@Param("id") UUID id);
}
