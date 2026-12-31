package com.sentinelshare.links;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class FileRecord {

    public enum Status { ACTIVE, EXPIRED, DESTROYED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String originalFileName;

    @Column(nullable = false)
    private String storedPath;

    @Column(length = 512)
    private String wrappedDek;

    private String iv;

    @Column(length = 64)
    private String sha256Hash;

    private String passwordSalt;
    private String passwordHash;

    @Column(unique = true, nullable = false)
    private String claimToken;

    private Long ownerId;

    // true while the encrypted file still has to be physically removed
    private Boolean wipePending;

    private int maxDownloads = 1;
    private int downloadCount = 0;
    private Instant expiresAt = Instant.now().plusSeconds(2 * 60 * 60);

    @Enumerated(EnumType.STRING)
    private Status status = Status.ACTIVE;

    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getOriginalFileName() { return originalFileName; }
    public void setOriginalFileName(String v) { originalFileName = v; }
    public boolean isWipePending() { return Boolean.TRUE.equals(wipePending); }
    public void setWipePending(boolean v) { wipePending = v; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long v) { ownerId = v; }
    public String getStoredPath() { return storedPath; }
    public void setStoredPath(String v) { storedPath = v; }
    public String getWrappedDek() { return wrappedDek; }
    public void setWrappedDek(String v) { wrappedDek = v; }
    public String getIv() { return iv; }
    public void setIv(String v) { iv = v; }
    public String getSha256Hash() { return sha256Hash; }
    public void setSha256Hash(String v) { sha256Hash = v; }
    public String getPasswordSalt() { return passwordSalt; }
    public void setPasswordSalt(String v) { passwordSalt = v; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String v) { passwordHash = v; }
    public String getClaimToken() { return claimToken; }
    public void setClaimToken(String v) { claimToken = v; }
    public int getMaxDownloads() { return maxDownloads; }
    public void setMaxDownloads(int v) { maxDownloads = v; }
    public int getDownloadCount() { return downloadCount; }
    public void setDownloadCount(int v) { downloadCount = v; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant v) { expiresAt = v; }
    public Status getStatus() { return status; }
    public void setStatus(Status v) { status = v; }
    public Instant getCreatedAt() { return createdAt; }
}