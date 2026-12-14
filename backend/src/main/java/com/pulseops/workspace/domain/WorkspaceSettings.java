package com.pulseops.workspace.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Singleton installation workspace configuration stored in workspace_settings.
 */
@Entity
@Table(name = "workspace_settings")
public class WorkspaceSettings {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @Column(name = "singleton_lock", nullable = false)
    private byte singletonLock = 1;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "environment_label", nullable = false, length = 60)
    private String environmentLabel;

    @Column(name = "region_label", nullable = false, length = 60)
    private String regionLabel;

    @Column(name = "setup_completed", nullable = false)
    private boolean setupCompleted;

    @Column(name = "setup_completed_at")
    private Instant setupCompletedAt;

    @Column(name = "registration_enabled", nullable = false)
    private boolean registrationEnabled;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected WorkspaceSettings() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public byte getSingletonLock() {
        return singletonLock;
    }

    public void setSingletonLock(byte singletonLock) {
        this.singletonLock = singletonLock;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEnvironmentLabel() {
        return environmentLabel;
    }

    public void setEnvironmentLabel(String environmentLabel) {
        this.environmentLabel = environmentLabel;
    }

    public String getRegionLabel() {
        return regionLabel;
    }

    public void setRegionLabel(String regionLabel) {
        this.regionLabel = regionLabel;
    }

    public boolean isSetupCompleted() {
        return setupCompleted;
    }

    public void setSetupCompleted(boolean setupCompleted) {
        this.setupCompleted = setupCompleted;
    }

    public Instant getSetupCompletedAt() {
        return setupCompletedAt;
    }

    public void setSetupCompletedAt(Instant setupCompletedAt) {
        this.setupCompletedAt = setupCompletedAt;
    }

    public boolean isRegistrationEnabled() {
        return registrationEnabled;
    }

    public void setRegistrationEnabled(boolean registrationEnabled) {
        this.registrationEnabled = registrationEnabled;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
