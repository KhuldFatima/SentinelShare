package com.sentinelshare.links;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FileRecordRepository extends JpaRepository<FileRecord, Long> {

    Optional<FileRecord> findByClaimToken(String claimToken);

    List<FileRecord> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    List<FileRecord> findByWipePendingTrue();

    List<FileRecord> findByStatus(FileRecord.Status status);
}