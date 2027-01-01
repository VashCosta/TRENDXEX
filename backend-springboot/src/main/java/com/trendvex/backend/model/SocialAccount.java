package com.trendvex.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "social_accounts")
public class SocialAccount {

    @Id
    @Column(length = 50, nullable = false)
    private String platform;

    @Column(name = "display_name", length = 120, nullable = false)
    private String displayName;

    @Column(name = "account_handle", length = 150)
    private String accountHandle;

    @Column(name = "connection_status", length = 50, nullable = false)
    private String connectionStatus = "disconnected";

    @Column(name = "permission_scope", columnDefinition = "TEXT")
    private String permissionScope;

    @Column(name = "last_synced_at")
    private Instant lastSyncedAt;

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getAccountHandle() {
        return accountHandle;
    }

    public void setAccountHandle(String accountHandle) {
        this.accountHandle = accountHandle;
    }

    public String getConnectionStatus() {
        return connectionStatus;
    }

    public void setConnectionStatus(String connectionStatus) {
        this.connectionStatus = connectionStatus;
    }

    public String getPermissionScope() {
        return permissionScope;
    }

    public void setPermissionScope(String permissionScope) {
        this.permissionScope = permissionScope;
    }

    public Instant getLastSyncedAt() {
        return lastSyncedAt;
    }

    public void setLastSyncedAt(Instant lastSyncedAt) {
        this.lastSyncedAt = lastSyncedAt;
    }
}
