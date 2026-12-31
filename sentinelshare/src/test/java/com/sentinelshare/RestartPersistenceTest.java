package com.sentinelshare;

import com.sentinelshare.audit.AuditLogRepository;
import com.sentinelshare.auth.AuthService;
import com.sentinelshare.links.FileRecord;
import com.sentinelshare.links.FileRecordRepository;
import com.sentinelshare.links.LinkService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/** Starts the application twice on a temporary file database, never the real one. */
class RestartPersistenceTest {

    @TempDir
    Path dir;

    private ConfigurableApplicationContext start() {
        String root = dir.toAbsolutePath().toString().replace('\\', '/');
        return new SpringApplicationBuilder(SentinelshareApplication.class).run(
                "--server.port=0",
                "--spring.datasource.url=jdbc:h2:file:" + root + "/db",
                "--spring.datasource.username=sa",
                "--spring.jpa.hibernate.ddl-auto=update",
                "--sentinelshare.master-key=",
                "--sentinelshare.key-file=" + root + "/master.key",
                "--sentinelshare.storage-dir=" + root + "/uploads");
    }

    private FileRecord find(ConfigurableApplicationContext app, String token) {
        return app.getBean(FileRecordRepository.class).findByClaimToken(token).orElseThrow();
    }

    @Test
    void dataAndKeySurviveARestart() throws Exception {
        String kept;
        String revoked;
        String expired;
        Path expiredFile;
        Long userId;
        Instant expiry;
        long auditCount;

        try (ConfigurableApplicationContext app = start()) {
            userId = app.getBean(AuthService.class).register("restart_user", "Password123").getId();
            LinkService links = app.getBean(LinkService.class);
            kept = links.create("a.txt", "hello".getBytes(), "secret123", 2, 3, userId).getClaimToken();
            links.download(kept, "secret123");
            revoked = links.create("b.txt", "b".getBytes(), null, 2, 3, userId).getClaimToken();
            links.destroy(revoked, userId);

            FileRecord old = links.create("c.txt", "c".getBytes(), null, 2, 3, userId);
            old.setExpiresAt(Instant.now().minusSeconds(5));
            app.getBean(FileRecordRepository.class).save(old);
            expired = old.getClaimToken();
            expiredFile = Path.of(old.getStoredPath());

            expiry = find(app, kept).getExpiresAt();
            auditCount = app.getBean(AuditLogRepository.class).count();
        }

        try (ConfigurableApplicationContext app = start()) {
            LinkService links = app.getBean(LinkService.class);
            assertEquals(userId, app.getBean(AuthService.class)
                    .authenticate("restart_user", "Password123").getId());
            assertEquals(3, links.listFor(userId).size());
            assertEquals(1, find(app, kept).getDownloadCount());
            assertEquals(expiry, find(app, kept).getExpiresAt());
            assertTrue(app.getBean(AuditLogRepository.class).count() >= auditCount);
            assertArrayEquals("hello".getBytes(), links.download(kept, "secret123").data());
            assertEquals(2, find(app, kept).getDownloadCount());
            assertThrows(ResponseStatusException.class, () -> links.download(revoked, null));
            assertThrows(ResponseStatusException.class, () -> links.download(expired, null));

            for (int i = 0; i < 40 && Files.exists(expiredFile); i++) {
                Thread.sleep(250);
            }
            assertFalse(Files.exists(expiredFile));
        }
    }
}
