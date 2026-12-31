package com.sentinelshare.links;

import com.sentinelshare.audit.AuditLoggerService;
import com.sentinelshare.auth.PasswordService;
import com.sentinelshare.security.CryptoService;
import com.sentinelshare.security.IntegrityService;
import com.sentinelshare.security.SecureWipeService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;



import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
public class LinkService {

    public record Download(String fileName, byte[] data) { }

    private final FileRecordRepository repository;
    private final PasswordService passwordService;
    private final CryptoService cryptoService;
    private final IntegrityService integrityService;
    private final SecureWipeService wipeService;
    private final AuditLoggerService auditLoggerService;
    private final SecretKey masterKey;
    private final Path storageDir;
    private final SecureRandom random = new SecureRandom();

    public LinkService(FileRecordRepository repository,
                       PasswordService passwordService,
                       CryptoService cryptoService,
                       IntegrityService integrityService,
                       AuditLoggerService auditLoggerService,
                       SecureWipeService wipeService,
                       @Value("${sentinelshare.master-key:}") String masterKeyBase64,
                       @Value("${sentinelshare.key-file}") String keyFile,
                       @Value("${sentinelshare.storage-dir:uploads}") String storageDir) throws Exception {
        this.repository = repository;
        this.passwordService = passwordService;
        this.cryptoService = cryptoService;
        this.integrityService = integrityService;
        this.wipeService = wipeService;
        this.auditLoggerService = auditLoggerService;
        this.masterKey = loadMasterKey(masterKeyBase64, Path.of(keyFile));
        this.storageDir = Path.of(storageDir);
        Files.createDirectories(this.storageDir);
    }

    /** Uses SENTINEL_MASTER_KEY if set, otherwise a key file kept outside the project. */
    private SecretKey loadMasterKey(String configured, Path keyFile) throws Exception {
        String base64 = configured;
        if (base64.isBlank() && Files.exists(keyFile)) {
            base64 = Files.readString(keyFile);
        }
        if (base64.isBlank()) {
            // A new key could not open existing files, so stop instead of replacing it
            if (repository.count() > 0) {
                throw new IllegalStateException("Master key is missing: restore " + keyFile);
            }
            SecretKey key = cryptoService.generateKey();
            Files.createDirectories(keyFile.toAbsolutePath().getParent());
            Files.writeString(keyFile, Base64.getEncoder().encodeToString(key.getEncoded()),
                    StandardOpenOption.CREATE_NEW);
            // Readable and writable by the owner only (Windows also protects the user folder)
            java.io.File file = keyFile.toFile();
            file.setReadable(false, false);
            file.setReadable(true, true);
            file.setWritable(false, false);
            file.setWritable(true, true);
            return key;
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(base64.trim());
        } catch (IllegalArgumentException e) {
            // The value itself is never included in the message
            throw new IllegalStateException("Master key is not valid Base64: check SENTINEL_MASTER_KEY or the key file");
        }
        if (bytes.length != 32) {
            throw new IllegalStateException("Master key must be 32 bytes");
        }
        return new SecretKeySpec(bytes, "AES");
    }

    public String generateToken() {
        byte[] bytes = new byte[32]; // 256 bits
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public FileRecord create(String fileName, byte[] plaintext, String password,
                             int expiryHours, int maxDownloads, Long ownerId) throws Exception {
        SecretKey dek = cryptoService.generateKey();
        byte[] encrypted = cryptoService.encrypt(plaintext, dek);

        Path path = storageDir.resolve(UUID.randomUUID() + ".enc");
        Files.write(path, encrypted);

        FileRecord record = new FileRecord();
        record.setOwnerId(ownerId);
        record.setOriginalFileName(fileName);
        record.setStoredPath(path.toString());
        record.setWrappedDek(cryptoService.wrapKey(dek, masterKey));
        // CryptoService puts the 12-byte IV at the start of the encrypted file
        record.setIv(Base64.getEncoder().encodeToString(Arrays.copyOf(encrypted, 12)));
        record.setSha256Hash(integrityService.computeSha256(plaintext));
        record.setClaimToken(generateToken());
        record.setMaxDownloads(maxDownloads);
        record.setExpiresAt(Instant.now().plusSeconds(expiryHours * 3600L));

        if (password != null && !password.isBlank()) {
            String salt = passwordService.generateSalt();
            record.setPasswordSalt(salt);
            record.setPasswordHash(passwordService.hashPassword(password, salt));
        }

        repository.save(record);
        audit(record, "FILE_UPLOADED", "user:" + ownerId, "Encrypted and stored");
        audit(record, "LINK_GENERATED", "user:" + ownerId, "Claim link issued");
        return record;
    }

    // synchronized: two people clicking at once cannot both use the last download
    public synchronized Download download(String token, String password) throws Exception {
        FileRecord record = find(token);

        if (record.getStatus() != FileRecord.Status.ACTIVE) {
            audit(record, "ACCESS_DENIED", "recipient", "Link is no longer active");
            throw new ResponseStatusException(HttpStatus.GONE, "This link is no longer available");
        }
        if (isFinished(record)) {
            expire(record);
            throw new ResponseStatusException(HttpStatus.GONE, "This link has expired");
        }
        if (record.getPasswordHash() != null && !passwordService.verifyPassword(
                password, record.getPasswordSalt(), record.getPasswordHash())) {
            audit(record, "ACCESS_DENIED", "recipient", "Missing or wrong password");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Password required or incorrect");
        }

        byte[] plaintext;
        try {
            SecretKey dek = cryptoService.unwrapKey(record.getWrappedDek(), masterKey);
            plaintext = cryptoService.decrypt(Files.readAllBytes(Path.of(record.getStoredPath())), dek);
        } catch (Exception e) {
            audit(record, "INTEGRITY_FAILED", "recipient", "Could not decrypt file");
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "File could not be verified");
        }
        if (!integrityService.verifySha256(plaintext, record.getSha256Hash())) {
            audit(record, "INTEGRITY_FAILED", "recipient", "SHA-256 mismatch");
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "File could not be verified");
        }

        record.setDownloadCount(record.getDownloadCount() + 1);
        repository.save(record);
        audit(record, "INTEGRITY_VERIFIED", "recipient", "SHA-256 matched");
        audit(record, "FILE_DOWNLOADED", "recipient", "Download " + record.getDownloadCount()
                + " of " + record.getMaxDownloads());

        if (record.getDownloadCount() >= record.getMaxDownloads()) {
            remove(record, FileRecord.Status.DESTROYED, "FILE_EXPIRED_WIPED",
                    "recipient", "Download limit reached");
        }
        return new Download(record.getOriginalFileName(), plaintext);
    }

    public record Summary(String token, String fileName, String status, String expiresAt,
                          int downloadsLeft) { }

    /** Only the records owned by this user. */
    public List<Summary> listFor(Long ownerId) {
        return repository.findByOwnerIdOrderByCreatedAtDesc(ownerId).stream().map(r -> {
            // Show EXPIRED at once, even before the scheduler has wiped the file
            boolean expired = r.getStatus() == FileRecord.Status.ACTIVE && isFinished(r);
            return new Summary(r.getClaimToken(), r.getOriginalFileName(),
                    expired ? "EXPIRED" : r.getStatus().name(), r.getExpiresAt().toString(),
                    Math.max(0, r.getMaxDownloads() - r.getDownloadCount()));
        }).toList();
    }

    /** Manual kill switch. Returns false if the file still has to be physically removed. */
    public synchronized boolean destroy(String token, Long userId) {
        FileRecord record = find(token);
        if (!userId.equals(record.getOwnerId())) {
            audit(record, "ACCESS_DENIED", "user:" + userId, "Destroy attempted by non-owner");
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner can destroy this link");
        }
        if (record.getStatus() != FileRecord.Status.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.GONE, "Already removed");
        }
        return remove(record, FileRecord.Status.DESTROYED, "FILE_DESTROYED",
                "user:" + userId, "Manual kill switch");
    }

    /** Called by the scheduler: closes finished links and retries failed deletions. */
    public synchronized void cleanup() {
        for (FileRecord record : repository.findByWipePendingTrue()) {
            if (wipe(record)) {
                audit(record, "CLEANUP_COMPLETED", "SYSTEM", "Pending file removal succeeded");
            }
        }
        for (FileRecord record : repository.findByStatus(FileRecord.Status.ACTIVE)) {
            if (isFinished(record)) {
                expire(record);
            }
        }
    }

    private boolean isFinished(FileRecord r) {
        return Instant.now().isAfter(r.getExpiresAt()) || r.getDownloadCount() >= r.getMaxDownloads();
    }

    private void expire(FileRecord record) {
        FileRecord.Status status = record.getDownloadCount() >= record.getMaxDownloads()
                ? FileRecord.Status.DESTROYED : FileRecord.Status.EXPIRED;
        remove(record, status, "FILE_EXPIRED_WIPED", "SYSTEM", "Automatic cleanup");
    }

    private boolean remove(FileRecord record, FileRecord.Status status, String event,
                           String actor, String reason) {
        // Delete the key first: without it the file can never be decrypted
        record.setWrappedDek(null);
        record.setStatus(status);
        record.setWipePending(true);
        repository.save(record);
        if (wipe(record)) {
            audit(record, event, actor, reason);
            return true;
        }
        audit(record, "CLEANUP_FAILED", actor, "File removal failed and will be retried: " + reason);
        return false;
    }

    private boolean wipe(FileRecord record) {
        try {
            wipeService.secureWipe(Path.of(record.getStoredPath()));
        } catch (IOException | RuntimeException e) {
            System.err.println("Wipe failed for record " + record.getId()
                    + ": " + e.getClass().getSimpleName());
            return false;
        }
        record.setWipePending(false);
        repository.save(record);
        return true;
    }

    private FileRecord find(String token) {
        return repository.findByClaimToken(token).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid link"));
    }

    private void audit(FileRecord record, String eventType, String actor, String details) {
        try {
            // Never log the real token: anyone reading the logs could use it
            String tokenRef = integrityService.computeSha256(
                    record.getClaimToken().getBytes(StandardCharsets.UTF_8)).substring(0, 12);
            auditLoggerService.log(tokenRef, eventType, actor, details);
            System.out.println("[AUDIT] " + tokenRef + " " + eventType + " - " + details);
        } catch (Exception e) {
            System.err.println("Audit logging failed: " + e.getMessage());
        }
    }
}
